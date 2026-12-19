package com.sirahub.controller;

import com.sirahub.service.MailException;
import com.sirahub.service.PasswordResetService;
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
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Password reset by email (FR-04).
 *
 * GET  /forgot-password  asks for the email address
 * POST /forgot-password  sends the link, then redirects
 * GET  /reset-password   opened from the link; asks for the new password
 * POST /reset-password   stores the new password, then redirects to the login page
 */
@WebServlet(name = "PasswordResetServlet", urlPatterns = {"/forgot-password", "/reset-password"})
public class PasswordResetServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(PasswordResetServlet.class.getName());

    private static final String FORGOT_VIEW = "/WEB-INF/views/auth/forgot-password.jsp";
    private static final String RESET_VIEW = "/WEB-INF/views/auth/reset-password.jsp";

    /** The token of the opened link waits in the session, so it leaves the address bar and the history. */
    private static final String SESSION_TOKEN = "sirahub.resetToken";

    private final transient PasswordResetService resetService = new PasswordResetService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if ("/forgot-password".equals(request.getServletPath())) {
            show(request, response, FORGOT_VIEW);
        } else if (request.getParameter("token") != null) {
            request.getSession().setAttribute(SESSION_TOKEN, request.getParameter("token"));
            response.setHeader("Cache-Control", "no-store");
            response.setHeader("Referrer-Policy", "no-referrer");
            response.sendRedirect(request.getContextPath() + "/reset-password");
        } else {
            showReset(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        boolean forgot = "/forgot-password".equals(request.getServletPath());
        if (!CsrfUtil.isValid(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute("formError", "error.form.expired");
            if (forgot) {
                show(request, response, FORGOT_VIEW);
            } else {
                showReset(request, response);
            }
        } else if (forgot) {
            sendLink(request, response);
        } else {
            reset(request, response);
        }
    }

    private void sendLink(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        LanguageUtil.choose(request, response);
        request.setAttribute("email", request.getParameter("email"));
        if (!resetService.isAvailable()) {
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            show(request, response, FORGOT_VIEW);
            return;
        }
        try {
            resetService.sendLink(request.getParameter("email"), (String) request.getAttribute("lang"));
            response.sendRedirect(request.getContextPath() + "/forgot-password?notice=sent");

        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("errors", e.getFieldErrors());
            show(request, response, FORGOT_VIEW);

        } catch (MailException e) {
            LOG.log(Level.SEVERE, "Password reset: the mail server does not work. Check sirahub.properties.", e);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("formError", "error.mail");
            show(request, response, FORGOT_VIEW);

        } catch (SQLException e) {
            throw new ServletException("Password reset failed because of a database error.", e);
        }
    }

    private void reset(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            if (!resetService.reset(sessionToken(request),
                    request.getParameter("password"), request.getParameter("confirmPassword"))) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                showReset(request, response);
                return;
            }
            LOG.info("Password changed with a reset link");
            RememberMe.forget(request, response);
            SessionUtil.signOut(request);
            response.sendRedirect(request.getContextPath() + "/login?notice=reset");

        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("errors", e.getFieldErrors());
            showReset(request, response);

        } catch (SQLException e) {
            throw new ServletException("Password reset failed because of a database error.", e);
        }
    }

    /** Shows the form, or a text that the link no longer works. */
    private void showReset(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("linkUsable", resetService.isUsable(sessionToken(request)));
        } catch (SQLException e) {
            throw new ServletException("The reset link could not be checked because of a database error.", e);
        }
        show(request, response, RESET_VIEW);
    }

    private void show(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        request.setAttribute("resetAvailable", resetService.isAvailable());
        request.setAttribute("linkMinutes", PasswordResetService.LINK_MINUTES);
        CsrfUtil.prepareToken(request);
        LanguageUtil.choose(request, response);
        response.setHeader("Cache-Control", "no-store");
        request.getRequestDispatcher(view).forward(request, response);
    }

    private static String sessionToken(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (String) session.getAttribute(SESSION_TOKEN);
    }
}
