package com.sirahub.controller;

import com.sirahub.model.User;
import com.sirahub.service.AuthService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Account pages. For now: Job Seeker registration (FR-01).
 *
 * GET  /register          shows the form
 * POST /register          creates the account, then redirects
 * GET  /register/success  shows the confirmation once
 */
@WebServlet(name = "AuthServlet", urlPatterns = {"/register", "/register/success"})
public class AuthServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(AuthServlet.class.getName());

    private static final String REGISTER_VIEW = "/WEB-INF/views/auth/register.jsp";
    private static final String SUCCESS_VIEW = "/WEB-INF/views/auth/register-success.jsp";

    /** Session key for the one-time confirmation shown after registering. */
    private static final String FLASH_REGISTERED_NAME = "sirahub.flash.registeredName";

    private final transient AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if ("/register/success".equals(request.getServletPath())) {
            showSuccess(request, response);
        } else {
            showForm(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (!"/register".equals(request.getServletPath())) {
            response.sendRedirect(request.getContextPath() + "/register");
            return;
        }

        String fullName = request.getParameter("fullName");
        String email = request.getParameter("email");

        if (!CsrfUtil.isValid(request)) {
            // setStatus, not sendError, so the form is shown instead of an error page.
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute("formError", "error.form.expired");
            keepInput(request, fullName, email);
            showForm(request, response);
            return;
        }

        try {
            User user = authService.registerJobSeeker(
                    fullName, email,
                    request.getParameter("password"),
                    request.getParameter("confirmPassword"));

            LOG.info("New Job Seeker registered, user_id=" + user.getUserId());

            // Post/Redirect/Get: refreshing the next page cannot submit the form again.
            request.getSession().setAttribute(FLASH_REGISTERED_NAME, user.getFullName());
            response.sendRedirect(request.getContextPath() + "/register/success");

        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            Map<String, String> errors = e.getFieldErrors();
            request.setAttribute("errors", errors);
            keepInput(request, fullName, email);
            showForm(request, response);

        } catch (SQLException e) {
            // Shown to the user as the generic 500 page; details go to the log only.
            throw new ServletException("Job Seeker registration failed because of a database error.", e);
        }
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        CsrfUtil.prepareToken(request);
        LanguageUtil.choose(request, response);
        noStore(response);
        request.getRequestDispatcher(REGISTER_VIEW).forward(request, response);
    }

    private void showSuccess(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        Object name = (session == null) ? null : session.getAttribute(FLASH_REGISTERED_NAME);
        if (name == null) {
            // Nothing to confirm, for example on a later visit.
            response.sendRedirect(request.getContextPath() + "/register");
            return;
        }
        session.removeAttribute(FLASH_REGISTERED_NAME);
        request.setAttribute("registeredName", name);
        LanguageUtil.choose(request, response);
        noStore(response);
        request.getRequestDispatcher(SUCCESS_VIEW).forward(request, response);
    }

    /** Puts the name and email back in the form. Passwords are never sent back. */
    private static void keepInput(HttpServletRequest request, String fullName, String email) {
        request.setAttribute("fullName", fullName);
        request.setAttribute("email", email);
    }

    /** Pages with a CSRF token or personal data should not be cached. */
    private static void noStore(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
    }
}
