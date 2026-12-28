package com.sirahub.controller;

import com.sirahub.model.Group;
import com.sirahub.model.SessionUser;
import com.sirahub.service.GroupService;
import com.sirahub.service.GroupService.Outcome;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Groups. AccessFilter lets in signed-in, active Job Seekers, Employers and HR Managers.
 *
 * GET  /groups?tab=yours|requested|discover&q=   the reader's groups, their requests, groups to discover
 * GET  /groups/new                               the form for a new group
 * GET  /groups/view?id=&tab=discussion|about|members|requests
 * GET  /groups/edit?id=                          the owner's form
 * POST /groups/create, /groups/update (id), /groups/delete (id)
 * POST /groups/join, /groups/withdraw, /groups/leave        id
 * POST /groups/manage      id, user, action = accept, decline, remove, promote, demote, owner
 * POST /groups/post        id, body: a post in the discussion (members only)
 * POST /groups/post/delete id, post: its author, an owner or an admin
 */
@WebServlet(name = "GroupServlet", urlPatterns = {"/groups", "/groups/new", "/groups/view", "/groups/edit",
        "/groups/create", "/groups/update", "/groups/delete", "/groups/join", "/groups/withdraw", "/groups/leave",
        "/groups/manage", "/groups/post", "/groups/post/delete"})
public class GroupServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEWS = "/WEB-INF/views/groups/";
    private static final Set<String> TABS = Set.of("yours", "requested", "discover");
    private static final Set<String> GROUP_TABS = Set.of("discussion", "about", "members", "requests");
    private static final Set<String> NOTICES = Set.of("created", "updated", "deleted", "joined", "requested",
            "withdrawn", "left", "accepted", "declined", "removed", "promoted", "demoted", "owner", "posted",
            "post-deleted");
    private static final List<String> FIELDS = List.of("name", "description", "rules", "privacy");

    private final transient GroupService groupService = new GroupService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = SessionUtil.currentUser(request);
        int me = user.getUserId();
        try {
            notice(request);
            switch (request.getServletPath()) {
                case "/groups" -> {
                    String tab = request.getParameter("tab");
                    tab = tab != null && TABS.contains(tab) ? tab : "yours";
                    String query = request.getParameter("q");
                    query = query == null ? "" : query.strip();
                    if (query.length() > 100) {
                        query = query.substring(0, 100);
                    }
                    if (!query.isEmpty()) {
                        tab = "discover";
                    }
                    request.setAttribute("tab", tab);
                    request.setAttribute("query", query);
                    request.setAttribute("groups", switch (tab) {
                        case "requested" -> groupService.requested(me);
                        case "discover" -> groupService.discover(me, query);
                        default -> groupService.mine(me);
                    });
                    request.setAttribute("requestedCount", groupService.requested(me).size());
                    MemberNav.prepare(request);
                    WebSupport.show(request, response, VIEWS + "home.jsp");
                }
                case "/groups/new" -> form(request, response, null, Map.of("privacy", "Public"));
                case "/groups/edit" -> {
                    Group group = groupService.find(me, WebSupport.number(request, "id"));
                    if (group == null || !group.isOwner()) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    form(request, response, group, Map.of("name", group.getName(),
                            "description", group.getDescription(),
                            "rules", group.getRules() == null ? "" : group.getRules(), "privacy", group.getPrivacy()));
                }
                case "/groups/view" -> view(request, response, me);
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("Groups could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if (Set.of("/groups", "/groups/new", "/groups/view", "/groups/edit").contains(path)) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (!CsrfUtil.isValid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        int me = user.getUserId();
        int groupId = WebSupport.number(request, "id");
        String base = request.getContextPath() + "/groups/view?id=" + groupId;
        try {
            switch (path) {
                case "/groups/create", "/groups/update" -> save(request, response, me, groupId, path);
                case "/groups/delete" -> {
                    if (!groupService.delete(me, groupId)) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    response.sendRedirect(request.getContextPath() + "/groups?notice=deleted");
                }
                case "/groups/join", "/groups/withdraw", "/groups/leave" -> {
                    Outcome outcome = switch (path) {
                        case "/groups/join" -> groupService.join(me, user.getFullName(), groupId);
                        case "/groups/withdraw" -> groupService.withdraw(me, groupId);
                        default -> groupService.leave(me, groupId);
                    };
                    if (outcome == Outcome.NOT_ALLOWED) {
                        response.sendError(HttpServletResponse.SC_CONFLICT);
                        return;
                    }
                    boolean toList = "list".equals(request.getParameter("back"));
                    String tab = request.getParameter("tab");
                    response.sendRedirect(toList
                            ? request.getContextPath() + "/groups?tab=" + (tab != null && TABS.contains(tab) ? tab : "yours")
                                    + "&notice=" + name(outcome)
                            : base + "&notice=" + name(outcome));
                }
                case "/groups/manage" -> {
                    String action = request.getParameter("action");
                    Outcome outcome = groupService.manage(me, user.getFullName(), groupId,
                            WebSupport.number(request, "user"), action == null ? "" : action);
                    if (outcome == Outcome.NOT_ALLOWED) {
                        // Not a manager of this group, or the action is above their role.
                        response.sendError(HttpServletResponse.SC_FORBIDDEN);
                        return;
                    }
                    String tab = outcome == Outcome.ACCEPTED || outcome == Outcome.DECLINED ? "requests" : "members";
                    response.sendRedirect(base + "&tab=" + tab + "&notice=" + name(outcome));
                }
                case "/groups/post" -> {
                    try {
                        if (groupService.post(me, user.getFullName(), groupId, request.getParameter("body")) == 0) {
                            response.sendError(HttpServletResponse.SC_FORBIDDEN);
                            return;
                        }
                    } catch (ValidationException e) {
                        request.setAttribute("errors", e.getFieldErrors());
                        request.setAttribute("postText", request.getParameter("body"));
                        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                        view(request, response, me);
                        return;
                    }
                    response.sendRedirect(base + "&notice=posted");
                }
                case "/groups/post/delete" -> {
                    if (!groupService.deletePost(me, groupId, WebSupport.number(request, "post"))) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                        return;
                    }
                    if ("1".equals(request.getHeader("X-SiraHub-Fetch"))) {
                        // dashboard.js removes the post from the page: no reload.
                        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                        return;
                    }
                    response.sendRedirect(base + "&notice=post-deleted");
                }
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("The group could not be changed because of a database error.", e);
        }
    }

    private void view(HttpServletRequest request, HttpServletResponse response, int me)
            throws ServletException, IOException, SQLException {
        Group group = groupService.find(me, WebSupport.number(request, "id"));
        if (group == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String tab = request.getParameter("tab");
        tab = tab != null && GROUP_TABS.contains(tab) ? tab : (group.isReadable() ? "discussion" : "about");
        if (!group.isReadable() && !"about".equals(tab) || "requests".equals(tab) && !group.isManager()) {
            tab = "about";
        }
        request.setAttribute("group", group);
        request.setAttribute("tab", tab);
        switch (tab) {
            case "discussion" -> request.setAttribute("posts",
                    groupService.posts(me, group, WebSupport.number(request, "page")));
            case "members" -> request.setAttribute("people", groupService.people(group.getGroupId(), "Member"));
            case "requests" -> request.setAttribute("people", groupService.people(group.getGroupId(), "Requested"));
            default -> {
            }
        }
        request.setAttribute("postReturn", "/groups/view?id=" + group.getGroupId());
        MemberNav.prepare(request);
        WebSupport.show(request, response, VIEWS + "view.jsp");
    }

    private void form(HttpServletRequest request, HttpServletResponse response, Group group, Map<String, String> form)
            throws ServletException, IOException, SQLException {
        request.setAttribute("group", group);
        request.setAttribute("form", form);
        MemberNav.prepare(request);
        WebSupport.show(request, response, VIEWS + "form.jsp");
    }

    private void save(HttpServletRequest request, HttpServletResponse response, int me, int groupId, String path)
            throws ServletException, IOException, SQLException {
        Map<String, String> input = WebSupport.read(request, FIELDS);
        boolean create = "/groups/create".equals(path);
        Group group = create ? null : groupService.find(me, groupId);
        if (!create && (group == null || !group.isOwner())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            if (create) {
                groupId = groupService.create(me, input);
            } else if (!groupService.update(me, groupId, input)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            form(request, response, group, input);
            return;
        }
        response.sendRedirect(request.getContextPath() + "/groups/view?id=" + groupId
                + "&notice=" + (create ? "created" : "updated") + (create ? "" : "&tab=about"));
    }

    private static void notice(HttpServletRequest request) {
        String notice = request.getParameter("notice");
        if (notice != null && NOTICES.contains(notice)) {
            request.setAttribute("notice", notice);
        }
    }

    private static String name(Outcome outcome) {
        return outcome.name().toLowerCase(Locale.ROOT);
    }

    /** For links that keep a search. */
    static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
