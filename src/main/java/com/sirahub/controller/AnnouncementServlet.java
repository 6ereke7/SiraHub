package com.sirahub.controller;

import com.sirahub.model.SessionUser;
import com.sirahub.service.AnnouncementService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.SessionUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * Announcements from the Admin to all members or to one role (FR-45).
 * AccessFilter lets only Admins into /admin and signed-in members into /announcements.
 *
 * GET  /admin/announcements?page=   the form and every announcement sent
 * POST /admin/announcements         audience (ALL or a role), subject, text
 * GET  /announcements?page=         the announcements meant for the member's role
 */
@WebServlet(name = "AnnouncementServlet", urlPatterns = {"/admin/announcements", "/announcements"})
public class AnnouncementServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final Logger LOG = Logger.getLogger(AnnouncementServlet.class.getName());

    private static final String ADMIN_VIEW = "/WEB-INF/views/admin/announcements.jsp";
    private static final String MEMBER_VIEW = "/WEB-INF/views/announcements.jsp";

    private final transient AnnouncementService service = new AnnouncementService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = SessionUtil.currentUser(request);
        try {
            if ("/admin/announcements".equals(request.getServletPath())) {
                showAdmin(request, response);
                return;
            }
            if (user.isAdmin()) {
                response.sendRedirect(request.getContextPath() + "/admin/announcements");
                return;
            }
            request.setAttribute("announcements", service.forRole(user.getRole(), WebSupport.number(request, "page")));
            WebSupport.show(request, response, MEMBER_VIEW);
        } catch (SQLException e) {
            throw new ServletException("The announcements could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!"/admin/announcements".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        try {
            if (WebSupport.isRefused(request, response)) {
                keepForm(request);
                showAdmin(request, response);
                return;
            }
            int adminId = SessionUtil.currentUser(request).getUserId();
            int reached = service.send(adminId, request.getParameter("audience"), request.getParameter("subject"),
                    request.getParameter("text"));
            LOG.info("Admin announcement sent to " + reached + " members, user_id=" + adminId);
            response.sendRedirect(request.getContextPath() + "/admin/announcements?notice=sent&count=" + reached);
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            keepForm(request);
            try {
                showAdmin(request, response);
            } catch (SQLException ex) {
                throw new ServletException("The announcements could not be loaded because of a database error.", ex);
            }
        } catch (SQLException e) {
            throw new ServletException("The announcement could not be sent because of a database error.", e);
        }
    }

    private void showAdmin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        request.setAttribute("announcements", service.all(WebSupport.number(request, "page")));
        request.setAttribute("audiences", AnnouncementService.AUDIENCES);
        request.setAttribute("maxSubject", AnnouncementService.MAX_SUBJECT);
        request.setAttribute("maxText", AnnouncementService.MAX_TEXT);
        request.setAttribute("sentCount", WebSupport.number(request, "count"));
        com.sirahub.util.LanguageUtil.choose(request, response);
        request.getRequestDispatcher(ADMIN_VIEW).forward(request, response);
    }

    private static void keepForm(HttpServletRequest request) {
        request.setAttribute("formAudience", request.getParameter("audience"));
        request.setAttribute("formSubject", request.getParameter("subject"));
        request.setAttribute("formText", request.getParameter("text"));
    }
}
