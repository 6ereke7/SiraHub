package com.sirahub.controller;

import com.sirahub.service.HRManagerService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
import com.sirahub.util.RememberMe;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * An invited HR Manager opens the link from their invitation and chooses
 * their own password (FR-22). Like the password reset link, it works once and
 * expires; the database keeps only a hash of the token.
 *
 * GET  /activate?token=...  keeps the token in the session and redirects, so it leaves the address bar
 * GET  /activate            asks for the password, or says that the link no longer works
 * POST /activate            stores the password, then redirects to the login page
 */
@WebServlet(name = "ActivateServlet", urlPatterns = {"/activate"})
public class ActivateServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(ActivateServlet.class.getName());

    private static final String VIEW = "/WEB-INF/views/auth/activate.jsp";
    private static final String SESSION_TOKEN = "sirahub.inviteToken";

    private final transient HRManagerService hrManagerService = new HRManagerService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (request.getParameter("token") != null) {
            request.getSession().setAttribute(SESSION_TOKEN, request.getParameter("token"));
            response.setHeader("Cache-Control", "no-store");
            response.setHeader("Referrer-Policy", "no-referrer");
            response.sendRedirect(request.getContextPath() + "/activate");
        } else {
            show(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CsrfUtil.isValid(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute("formError", "error.form.expired");
            show(request, response);
            return;
        }
        try {
            if (!hrManagerService.activate(sessionToken(request),
                    request.getParameter("password"), request.getParameter("confirmPassword"))) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                show(request, response);
                return;
            }
            LOG.info("HR Manager account activated with an invitation link");
            RememberMe.forget(request, response);
            SessionUtil.signOut(request);
            response.sendRedirect(request.getContextPath() + "/login?notice=activated");
        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("errors", e.getFieldErrors());
            show(request, response);
        } catch (SQLException e) {
            throw new ServletException("The account could not be activated because of a database error.", e);
        }
    }

    /** Shows the form for a working link, or a text that it no longer works. */
    private void show(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("invite", hrManagerService.findInvite(sessionToken(request)));
        } catch (SQLException e) {
            throw new ServletException("The invitation could not be checked because of a database error.", e);
        }
        CsrfUtil.prepareToken(request);
        LanguageUtil.choose(request, response);
        response.setHeader("Cache-Control", "no-store");
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    private static String sessionToken(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (String) session.getAttribute(SESSION_TOKEN);
    }
}
