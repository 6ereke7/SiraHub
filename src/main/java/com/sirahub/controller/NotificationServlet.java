package com.sirahub.controller;

import com.sirahub.dao.NotificationDAO;
import com.sirahub.service.NotificationService;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * The notifications of the signed-in member, for every role (Phase 4 of the
 * expansion). AccessFilter lets in signed-in, active users only.
 *
 * GET  /notifications?page=&show=      newest first, 20 a page; show = (all), unread, jobs, posts or mentions
 * GET  /notifications/count            {"notifications":n,"messages":n,"invitations":n}, for the badges
 * POST /notifications/open      id: marks it read and goes to its page
 * POST /notifications/read      id: marks it read and stays
 * POST /notifications/read-all  marks all read
 * POST /notifications/unread    id: marks it unread again
 * POST /notifications/delete    id: removes it from the list
 */
@WebServlet(name = "NotificationServlet", urlPatterns = {"/notifications", "/notifications/count", "/notifications/open",
        "/notifications/read", "/notifications/read-all", "/notifications/unread", "/notifications/delete"})
public class NotificationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VIEW = "/WEB-INF/views/notifications/home.jsp";

    private final transient NotificationService notificationService = new NotificationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int me = SessionUtil.currentUser(request).getUserId();
        if ("/notifications/count".equals(request.getServletPath())) {
            sendCounts(response, me);
            return;
        }
        if (!"/notifications".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        try {
            String show = show(request);
            request.setAttribute("unreadOnly", "unread".equals(show));
            request.setAttribute("show", show);
            request.setAttribute("notifications", notificationService.page(me,
                    Math.max(1, WebSupport.number(request, "page")), FILTERS.get(show)));
            String notice = request.getParameter("notice");
            request.setAttribute("notice", notice != null && java.util.Set.of("all-read", "deleted").contains(notice)
                    ? notice : null);
            MemberNav.prepare(request);
            WebSupport.show(request, response, VIEW);
        } catch (SQLException e) {
            throw new ServletException("Notifications could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if ("/notifications".equals(path) || "/notifications/count".equals(path)) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (!CsrfUtil.isValid(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        int me = SessionUtil.currentUser(request).getUserId();
        String list = request.getContextPath() + "/notifications" + pageSuffix(request);
        try {
            if ("/notifications/read-all".equals(path)) {
                notificationService.markAllRead(me);
                response.sendRedirect(request.getContextPath() + "/notifications?notice=all-read");
                return;
            }
            if ("/notifications/delete".equals(path) || "/notifications/unread".equals(path)) {
                int id = WebSupport.number(request, "id");
                boolean done = "/notifications/delete".equals(path)
                        ? notificationService.delete(me, id) : notificationService.markUnread(me, id);
                if (!done) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                String back = list + ("/notifications/delete".equals(path)
                        ? (list.contains("?") ? "&" : "?") + "notice=deleted" : "");
                response.sendRedirect(back);
                return;
            }
            String link = notificationService.markRead(me, WebSupport.number(request, "id"));
            if (link == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            } else if ("/notifications/open".equals(path) && isSafe(link)) {
                response.sendRedirect(request.getContextPath() + forRole(link, SessionUtil.currentUser(request)));
            } else {
                response.sendRedirect(list);
            }
        } catch (SQLException e) {
            throw new ServletException("The notification could not be changed because of a database error.", e);
        }
    }

    private static String pageSuffix(HttpServletRequest request) {
        int page = WebSupport.number(request, "page");
        String show = show(request);
        boolean filtered = !"all".equals(show);
        String suffix = (page > 1 ? "page=" + page : "") + (filtered ? (page > 1 ? "&" : "") + "show=" + show : "");
        return suffix.isEmpty() ? "" : "?" + suffix;
    }

    /** The filters of the list, by the value of "show". */
    private static final java.util.Map<String, NotificationDAO.Filter> FILTERS = java.util.Map.of(
            "all", NotificationDAO.Filter.ALL, "unread", NotificationDAO.Filter.UNREAD,
            "jobs", NotificationDAO.Filter.JOBS, "posts", NotificationDAO.Filter.POSTS,
            "mentions", NotificationDAO.Filter.MENTIONS);

    private static String show(HttpServletRequest request) {
        String show = request.getParameter("show");
        return show != null && FILTERS.containsKey(show) ? show : "all";
    }

    private static final com.sirahub.service.DashboardService DASHBOARD = new com.sirahub.service.DashboardService();

    /** The waiting counts of the menu, which the pages refresh every half minute. */
    private static void sendCounts(HttpServletResponse response, int me) throws ServletException, IOException {
        com.sirahub.model.MemberCounts counts;
        try {
            counts = DASHBOARD.counts(me);
        } catch (SQLException e) {
            throw new ServletException("Counts could not be loaded because of a database error.", e);
        }
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write("{\"notifications\":" + counts.getNotifications() + ",\"messages\":"
                + counts.getMessages() + ",\"invitations\":" + counts.getInvitations() + "}");
    }

    /** Stored pages are written by SiraHub itself; still, only a page of this site is followed. */
    /**
     * News about a vacancy or an application links to the Employer's pages. An
     * HR Manager who posted the vacancy opens the same record in the HR area.
     */
    static String forRole(String link, com.sirahub.model.SessionUser user) {
        if (user == null || !user.isHrManager()) {
            return link;
        }
        if (link.startsWith("/employer/vacancy?")) {
            return "/hr/job?" + link.substring("/employer/vacancy?".length());
        }
        if (link.startsWith("/employer/application?")) {
            return "/hr/application?" + link.substring("/employer/application?".length());
        }
        if (link.equals("/employer/jobs")) {
            return "/hr/jobs";
        }
        return link;
    }

    static boolean isSafe(String link) {
        return link != null && link.startsWith("/") && !link.startsWith("//")
                && link.chars().noneMatch(c -> c == '\\' || c < 0x21 || c == 0x7f);
    }
}
