package com.sirahub.controller;

import com.sirahub.model.Role;
import com.sirahub.model.SessionUser;
import com.sirahub.model.User;
import com.sirahub.service.AuthService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
import com.sirahub.util.SessionUtil;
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
 * Account pages: login (FR-02), logout (FR-03) and Job Seeker registration (FR-01).
 *
 * GET  /login             shows the form, shared by all roles
 * POST /login             signs the user in, then redirects
 * POST /logout            ends the session, then redirects to the login page
 * GET  /register          shows the form
 * POST /register          creates the account, then redirects
 * GET  /register/success  shows the confirmation once
 */
@WebServlet(name = "AuthServlet", 
        urlPatterns = {"/login", "/logout", "/register", "/register/success"})
public class AuthServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(AuthServlet.class.getName());

    private static final String LOGIN_VIEW = "/WEB-INF/views/auth/login.jsp";
    private static final String REGISTER_VIEW = "/WEB-INF/views/auth/register.jsp";
    private static final String SUCCESS_VIEW = "/WEB-INF/views/auth/register-success.jsp";

    /** Session key for the one-time confirmation shown after registering. */
    private static final String FLASH_REGISTERED_NAME = "sirahub.flash.registeredName";

    private final transient AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String path = request.getServletPath();
        if ("/register/success".equals(path)) {
            showSuccess(request, response);
        } else if ("/logout".equals(path) || SessionUtil.currentUser(request) != null) {
            // Logout needs the button, so a link on another site cannot sign anyone out.
            response.sendRedirect(startPage(request));
        } else if ("/login".equals(path)) {
            showLogin(request, response);
        } else {
            showForm(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        switch (request.getServletPath()) {
            case "/login" -> login(request, response);
            case "/logout" -> logout(request, response);
            case "/register" -> register(request, response);
            default -> response.sendRedirect(request.getContextPath() + "/register");
        }
    }

    private void login(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setAttribute("email", request.getParameter("email"));

        if (!CsrfUtil.isValid(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute("formError", "error.form.expired");
            showLogin(request, response);
            return;
        }

        try {
            User user = authService.login(request.getParameter("email"), request.getParameter("password"));
            SessionUtil.signIn(request, user);
            LOG.info("Login, user_id=" + user.getUserId());
            response.sendRedirect(startPage(request));

        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("errors", e.getFieldErrors());
            request.setAttribute("formError", e.getFieldErrors().get(AuthService.FORM));
            showLogin(request, response);

        } catch (SQLException e) {
            throw new ServletException("Login failed because of a database error.", e);
        }
    }

    private void logout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        SessionUser user = SessionUtil.currentUser(request);
        if (user != null && !CsrfUtil.isValid(request)) {
            response.sendRedirect(startPage(request));
            return;
        }
        if (user != null) {
            LOG.info("Logout, user_id=" + user.getUserId());
        }
        SessionUtil.signOut(request);
        response.sendRedirect(request.getContextPath() + "/login?notice=out");
    }

    private void register(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (SessionUtil.currentUser(request) != null) {
            response.sendRedirect(startPage(request));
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

    /** Where a user goes after login. Only Admins have their own page so far. */
    private static String startPage(HttpServletRequest request) {
        SessionUser user = SessionUtil.currentUser(request);
        boolean admin = user != null && user.getRole() == Role.ADMIN;
        return request.getContextPath() + (admin ? "/admin" : "/");
    }

    private void showLogin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        CsrfUtil.prepareToken(request);
        LanguageUtil.choose(request, response);
        noStore(response);
        request.getRequestDispatcher(LOGIN_VIEW).forward(request, response);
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
