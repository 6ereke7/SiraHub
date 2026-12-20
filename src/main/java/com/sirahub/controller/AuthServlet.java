package com.sirahub.controller;

import com.sirahub.model.Registration;
import com.sirahub.model.Role;
import com.sirahub.model.SessionUser;
import com.sirahub.model.User;
import com.sirahub.service.AuthService;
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
 * Account pages: login (FR-02), logout (FR-03) and registration (FR-01).
 *
 * GET  /login             shows the form, shared by all roles
 * POST /login             signs the user in, then redirects
 * POST /logout            ends the session, then redirects to the login page
 * GET  /register          shows the form
 * POST /register          creates the account, then redirects
 * GET  /register/success  shows the confirmation once
 *
 * A visitor who chose "Apply now" arrives with "job", the id of the vacancy,
 * and comes back to it after login. Only this number is ever passed on, never
 * an address, so nobody can make SiraHub redirect to another site.
 */
@WebServlet(name = "AuthServlet", 
        urlPatterns = {"/login", "/logout", "/register", "/register/success"})
public class AuthServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(AuthServlet.class.getName());

    private static final String LOGIN_VIEW = "/WEB-INF/views/auth/login.jsp";
    private static final String REGISTER_VIEW = "/WEB-INF/views/auth/register.jsp";
    private static final String SUCCESS_VIEW = "/WEB-INF/views/auth/register-success.jsp";

    /** Session keys for the one-time confirmation shown after registering. */
    private static final String FLASH_REGISTERED_NAME = "sirahub.flash.registeredName";
    private static final String FLASH_REGISTERED_ROLE = "sirahub.flash.registeredRole";

    /** Session key for the vacancy that a visitor wants to apply for after registering. */
    private static final String CHOSEN_JOB = "sirahub.chosenJob";

    private final transient AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String path = request.getServletPath();
        if ("/register/success".equals(path)) {
            showSuccess(request, response);
        } else if ("/logout".equals(path) || SessionUtil.currentUser(request) != null) {
            // Logout needs the button, so a link on another site cannot sign anyone out.
            response.sendRedirect(pageAfterLogin(request));
        } else if ("/login".equals(path)) {
            showLogin(request, response);
        } else {
            if (chosenJob(request) != 0) {
                request.getSession().setAttribute(CHOSEN_JOB, chosenJob(request));
            }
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

        boolean remember = request.getParameter("remember") != null;
        request.setAttribute("email", request.getParameter("email"));
        request.setAttribute("remember", remember);

        if (!CsrfUtil.isValid(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute("formError", "error.form.expired");
            showLogin(request, response);
            return;
        }

        try {
            User user = authService.login(request.getParameter("email"), request.getParameter("password"));
            SessionUtil.signIn(request, user);
            if (remember) {
                RememberMe.remember(request, response, user);
            } else {
                RememberMe.forget(request, response);
            }
            LOG.info("Login, user_id=" + user.getUserId());
            response.sendRedirect(pageAfterLogin(request));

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
        RememberMe.forget(request, response);
        SessionUtil.signOut(request);
        response.sendRedirect(request.getContextPath() + "/login?notice=out");
    }

    private void register(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if (SessionUtil.currentUser(request) != null) {
            response.sendRedirect(startPage(request));
            return;
        }

        keepInput(request);

        if (!CsrfUtil.isValid(request)) {
            // setStatus, not sendError, so the form is shown instead of an error page.
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute("formError", "error.form.expired");
            showForm(request, response);
            return;
        }

        try {
            User user = authService.register(new Registration(
                    chosenRole(request),
                    request.getParameter("fullName"),
                    request.getParameter("email"),
                    request.getParameter("companyName"),
                    request.getParameter("password"),
                    request.getParameter("confirmPassword"),
                    request.getParameter("terms") != null));

            LOG.info("New " + user.getRole().getDbValue() + " registered, user_id=" + user.getUserId());

            // Post/Redirect/Get: refreshing the next page cannot submit the form again.
            request.getSession().setAttribute(FLASH_REGISTERED_NAME, user.getFullName());
            request.getSession().setAttribute(FLASH_REGISTERED_ROLE, user.getRole());
            response.sendRedirect(request.getContextPath() + "/register/success");

        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("errors", e.getFieldErrors());
            showForm(request, response);

        } catch (SQLException e) {
            // Shown to the user as the generic 500 page; details go to the log only.
            throw new ServletException("Registration failed because of a database error.", e);
        }
    }

    /** Returns a Job Seeker to the vacancy they chose before login. Everybody else gets their start page. */
    private static String pageAfterLogin(HttpServletRequest request) {
        int jobId = chosenJob(request);
        if (jobId != 0 && SessionUtil.currentUser(request).isJobSeeker()) {
            return request.getContextPath() + "/seeker/apply?job=" + jobId;
        }
        return startPage(request);
    }

    /** The vacancy that a visitor wants to apply for, or 0. Anything that is not a number is ignored. */
    private static int chosenJob(HttpServletRequest request) {
        return WebSupport.number(request, "job");
    }

    /** The first page of a user. Job Seekers start on the home page, where the vacancies are. */
    private static String startPage(HttpServletRequest request) {
        SessionUser user = SessionUtil.currentUser(request);
        String page = "/";
        if (user != null && user.isAdmin()) {
            page = "/admin";
        } else if (user != null && user.isEmployer()) {
            page = "/employer";
        } else if (user != null && user.isHrManager()) {
            page = "/hr";
        }
        return request.getContextPath() + page;
    }

    private void showLogin(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        CsrfUtil.prepareToken(request);
        request.setAttribute("chosenJob", chosenJob(request));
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
        request.setAttribute("registeredRole", session.getAttribute(FLASH_REGISTERED_ROLE));
        request.setAttribute("chosenJob", session.getAttribute(CHOSEN_JOB));
        session.removeAttribute(CHOSEN_JOB);
        session.removeAttribute(FLASH_REGISTERED_NAME);
        session.removeAttribute(FLASH_REGISTERED_ROLE);
        request.setAttribute("registeredName", name);
        LanguageUtil.choose(request, response);
        noStore(response);
        request.getRequestDispatcher(SUCCESS_VIEW).forward(request, response);
    }

    /** The two choices of the form. Anything else is refused, so nobody becomes Admin or HR Manager (FR-06). */
    private static Role chosenRole(HttpServletRequest request) {
        String choice = request.getParameter("accountType");
        if ("seeker".equals(choice)) {
            return Role.JOB_SEEKER;
        }
        return "employer".equals(choice) ? Role.EMPLOYER : null;
    }

    /** Puts the input back in the form. Passwords are never sent back. */
    private static void keepInput(HttpServletRequest request) {
        for (String field : new String[] {"accountType", "fullName", "email", "companyName", "terms"}) {
            request.setAttribute(field, request.getParameter(field));
        }
    }

    /** Pages with a CSRF token or personal data should not be cached. */
    private static void noStore(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
    }
}
