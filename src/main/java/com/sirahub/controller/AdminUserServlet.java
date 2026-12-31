package com.sirahub.controller;

import com.sirahub.dao.AdminDAO;
import com.sirahub.dao.AuditDAO;
import com.sirahub.model.AccountStatus;
import com.sirahub.model.Role;
import com.sirahub.service.AdminToolsService;
import com.sirahub.service.RoleChangePolicy;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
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

/**
 * The Admin views and searches all accounts (FR-38) and activates,
 * deactivates or blocks them (FR-39). AccessFilter lets only Admins in.
 *
 * GET  /admin/users?q=&role=&status=&page=
 * GET  /admin/user?id=          one account with its details and the Admin actions recorded for it
 * POST /admin/users/status   id, from (the status the Admin saw), to, and the list filters
 * POST /admin/users/role     id, from (the role the Admin saw), to: Employer and HR Manager only (FR-40)
 * GET  /admin/users/activity?q=&event=&user=&page=   sign-ins and account changes of members (FR-44)
 */
@WebServlet(name = "AdminUserServlet",
        urlPatterns = {"/admin/users", "/admin/user", "/admin/users/status", "/admin/users/role",
                "/admin/users/activity"})
public class AdminUserServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEW = "/WEB-INF/views/admin/users.jsp";
    private static final String DETAIL_VIEW = "/WEB-INF/views/admin/user.jsp";
    private static final String EVENTS_VIEW = "/WEB-INF/views/admin/account-activity.jsp";

    private final transient AdminToolsService adminTools = new AdminToolsService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("/admin/user".equals(request.getServletPath())) {
            showDetail(request, response);
            return;
        }
        if ("/admin/users/activity".equals(request.getServletPath())) {
            showEvents(request, response);
            return;
        }
        if (!"/admin/users".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String query = AdminTools.text(request, "q");
        Role role = role(request.getParameter("role"));
        AccountStatus status = status(request.getParameter("status"));
        try {
            request.setAttribute("users", adminTools.users(query, role, status, AdminTools.number(request, "page")));
        } catch (SQLException e) {
            throw new ServletException("The accounts could not be loaded because of a database error.", e);
        }
        request.setAttribute("q", query);
        request.setAttribute("roleFilter", role == null ? "" : role.name());
        request.setAttribute("statusFilter", status == null ? "" : status.name());
        request.setAttribute("roles", List.of(Role.values()));
        request.setAttribute("statuses", List.of(AccountStatus.values()));
        request.setAttribute("filterQuery", filterQuery(request));
        LanguageUtil.choose(request, response);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if (!"/admin/users/status".equals(path) && !"/admin/users/role".equals(path)) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (!CsrfUtil.isValid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        if ("/admin/users/role".equals(path)) {
            changeRole(request, response);
            return;
        }
        boolean changed;
        try {
            changed = adminTools.changeUserStatus(SessionUtil.currentUser(request).getUserId(),
                    AdminTools.number(request, "id"),
                    status(request.getParameter("from")), status(request.getParameter("to")));
        } catch (SQLException e) {
            throw new ServletException("The account could not be changed because of a database error.", e);
        }
        String notice = "notice=" + (changed ? "changed" : "unchanged");
        if ("detail".equals(request.getParameter("back"))) {
            response.sendRedirect(request.getContextPath() + "/admin/user?id=" + AdminTools.number(request, "id")
                    + "&" + notice);
            return;
        }
        String back = filterQuery(request);
        response.sendRedirect(request.getContextPath() + "/admin/users?" + back + (back.isEmpty() ? "" : "&")
                + "notice=" + (changed ? "changed" : "unchanged"));
    }

    private void changeRole(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int id = AdminTools.number(request, "id");
        RoleChangePolicy.Result result;
        try {
            result = adminTools.changeUserRole(SessionUtil.currentUser(request).getUserId(), id,
                    role(request.getParameter("from")), role(request.getParameter("to")));
        } catch (SQLException e) {
            throw new ServletException("The role could not be changed because of a database error.", e);
        }
        response.sendRedirect(request.getContextPath() + "/admin/user?id=" + id + "&role=" + result.name());
    }

    /** The account activity log: newest first, by member, kind of event or one account. */
    private void showEvents(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String query = AdminTools.text(request, "q");
        String event = request.getParameter("event");
        if (event == null || !com.sirahub.dao.AccountEventDAO.EVENTS.contains(event)) {
            event = null;
        }
        int userId = Math.max(0, AdminTools.number(request, "user"));
        try {
            if (userId > 0) {
                AdminDAO.UserRow account = adminTools.user(userId);
                if (account == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                request.setAttribute("account", account);
            }
            request.setAttribute("events", com.sirahub.service.AccountEvents.find(query, event, userId,
                    AdminTools.number(request, "page")));
        } catch (SQLException e) {
            throw new ServletException("The account activity could not be loaded because of a database error.", e);
        }
        request.setAttribute("q", query);
        request.setAttribute("eventFilter", event == null ? "" : event);
        request.setAttribute("userFilter", userId);
        request.setAttribute("eventTypes", com.sirahub.dao.AccountEventDAO.EVENTS);
        LanguageUtil.choose(request, response);
        request.getRequestDispatcher(EVENTS_VIEW).forward(request, response);
    }

    private void showDetail(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int id = AdminTools.number(request, "id");
        try {
            AdminDAO.UserRow user = adminTools.user(id);
            if (user == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            request.setAttribute("account", user);
            // Employer and HR Manager can swap roles; other accounts keep theirs (RoleChangePolicy).
            request.setAttribute("otherRole", RoleChangePolicy.otherRole(user.getRole()));
            request.setAttribute("actions",
                    adminTools.actions(AuditDAO.Target.USER, id, AdminTools.number(request, "page")));
        } catch (SQLException e) {
            throw new ServletException("The account could not be loaded because of a database error.", e);
        }
        LanguageUtil.choose(request, response);
        request.getRequestDispatcher(DETAIL_VIEW).forward(request, response);
    }

    /** The filters of the list, so that the Admin returns to the same page after a change. */
    private static String filterQuery(HttpServletRequest request) {
        StringBuilder query = new StringBuilder();
        String q = AdminTools.text(request, "q");
        Role role = role(request.getParameter("role"));
        AccountStatus status = status(request.getParameter("status"));
        int page = AdminTools.number(request, "page");
        if (!q.isEmpty()) {
            query.append("&q=").append(URLEncoder.encode(q, StandardCharsets.UTF_8));
        }
        if (role != null) {
            query.append("&role=").append(role.name());
        }
        if (status != null) {
            query.append("&status=").append(status.name());
        }
        if (page > 1) {
            query.append("&page=").append(page);
        }
        return query.isEmpty() ? "" : query.substring(1);
    }

    private static Role role(String value) {
        for (Role role : Role.values()) {
            if (role.name().equals(value)) {
                return role;
            }
        }
        return null;
    }

    private static AccountStatus status(String value) {
        for (AccountStatus status : AccountStatus.values()) {
            if (status.name().equals(value)) {
                return status;
            }
        }
        return null;
    }
}
