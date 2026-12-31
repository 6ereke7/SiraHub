package com.sirahub.controller;

import com.sirahub.model.Registration;
import com.sirahub.model.Role;
import com.sirahub.model.SessionUser;
import com.sirahub.model.User;
import com.sirahub.service.AuthService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
import com.sirahub.util.Presence;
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
 * GET, POST /login/two-step  the second step for an account with two-step login: a code from the app
 *
 * A visitor who chose "Apply now" arrives with "job", the id of the vacancy,
 * and comes back to it after login. Only this number is ever passed on, never
 * an address, so nobody can make SiraHub redirect to another site.
 */
@WebServlet(name = "AuthServlet", 
        urlPatterns = {"/login", "/logout", "/register", "/register/success", "/login/two-step"})
public class AuthServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(AuthServlet.class.getName());

    private static final String LOGIN_VIEW = "/WEB-INF/views/auth/login.jsp";
    private static final String REGISTER_VIEW = "/WEB-INF/views/auth/register.jsp";
    private static final String SUCCESS_VIEW = "/WEB-INF/views/auth/register-success.jsp";
    private static final String TWO_STEP_VIEW = "/WEB-INF/views/auth/two-step.jsp";

    /** Session key of a login whose password was right and that waits for its code. */
    private static final String PENDING = "sirahub.twoStep";
    /** A waiting login ends after this many wrong codes, or after this long. */
    private static final int MAX_CODE_ATTEMPTS = 5;
    private static final long PENDING_SECONDS = 300;

    /** The password was right; the code from the app is still needed. */
    private record PendingLogin(int userId, boolean adding, boolean remember, int jobId, long since, int attempts)
            implements java.io.Serializable {
        PendingLogin tried() {
            return new PendingLogin(userId, adding, remember, jobId, since, attempts + 1);
        }
    }

    /** Session keys for the one-time confirmation shown after registering. */
    private static final String FLASH_REGISTERED_NAME = "sirahub.flash.registeredName";
    private static final String FLASH_REGISTERED_ROLE = "sirahub.flash.registeredRole";

    /** Session key for the vacancy that a visitor wants to apply for after registering. */
    private static final String CHOSEN_JOB = "sirahub.chosenJob";

    private final transient AuthService authService = new AuthService();
    private final transient com.sirahub.service.TwoStepService twoStepService =
            new com.sirahub.service.TwoStepService();
    private final transient com.sirahub.service.DeviceService deviceService =
            new com.sirahub.service.DeviceService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String path = request.getServletPath();
        if ("/login/two-step".equals(path)) {
            if (pending(request) == null) {
                response.sendRedirect(request.getContextPath() + "/login?notice=twostep");
            } else {
                showTwoStep(request, response);
            }
        } else if ("/register/success".equals(path)) {
            showSuccess(request, response);
        } else if ("/login".equals(path) && isAddMode(request)) {
            if (isFull(request)) {
                response.sendRedirect(request.getContextPath() + "/account/accounts?notice=full");
            } else {
                showLogin(request, response);
            }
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
            case "/login/two-step" -> secondStep(request, response);
            case "/logout" -> logout(request, response);
            case "/register" -> register(request, response);
            default -> response.sendRedirect(request.getContextPath() + "/register");
        }
    }

    private void login(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        boolean adding = isAddMode(request);
        boolean remember = !adding && request.getParameter("remember") != null;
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
            if (twoStepService.isOn(user.getUserId())) {
                // Nobody is signed in yet: the code from the app comes first.
                request.getSession().setAttribute(PENDING, new PendingLogin(user.getUserId(), adding, remember,
                        chosenJob(request), java.time.Instant.now().getEpochSecond(), 0));
                LOG.info("Password right, waiting for the two-step code, user_id=" + user.getUserId());
                response.sendRedirect(request.getContextPath() + "/login/two-step");
                return;
            }
            finishLogin(request, response, user, adding, remember, chosenJob(request));

        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("errors", e.getFieldErrors());
            request.setAttribute("formError", e.getFieldErrors().get(AuthService.FORM));
            showLogin(request, response);

        } catch (SQLException e) {
            throw new ServletException("Login failed because of a database error.", e);
        }
    }

    /** Signs the user in after the password (and the code, if two-step login is on). */
    private void finishLogin(HttpServletRequest request, HttpServletResponse response, User user, boolean adding,
            boolean remember, int jobId) throws ServletException, IOException, SQLException {
        if (adding) {
            addAccount(request, response, user);
            return;
        }
        SessionUtil.signIn(request, user);
        welcomeBack(request, user);
        String device = deviceService.start(request, user.getUserId(), remember);
        if (remember) {
            RememberMe.remember(request, response, user, device);
        } else {
            RememberMe.forget(request, response);
        }
        LOG.info("Login, user_id=" + user.getUserId());
        com.sirahub.service.AccountEvents.record(user.getUserId(), "login");
        if (jobId != 0 && SessionUtil.currentUser(request).isJobSeeker()) {
            response.sendRedirect(request.getContextPath() + "/seeker/apply?job=" + jobId);
        } else {
            response.sendRedirect(startPage(request));
        }
    }

    /** The waiting login of this browser, or null if there is none or it is too old. */
    private static PendingLogin pending(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object value = session == null ? null : session.getAttribute(PENDING);
        if (value instanceof PendingLogin login
                && java.time.Instant.now().getEpochSecond() - login.since() <= PENDING_SECONDS) {
            return login;
        }
        if (session != null) {
            session.removeAttribute(PENDING);
        }
        return null;
    }

    /** The second step: the code from the authenticator app, or a recovery code. */
    private void secondStep(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        PendingLogin login = pending(request);
        if (login == null) {
            response.sendRedirect(request.getContextPath() + "/login?notice=twostep");
            return;
        }
        if (!CsrfUtil.isValid(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute("formError", "error.form.expired");
            showTwoStep(request, response);
            return;
        }
        try {
            if (!twoStepService.verifyLogin(login.userId(), request.getParameter("code"))) {
                PendingLogin tried = login.tried();
                LOG.info("Wrong two-step code, user_id=" + login.userId());
                com.sirahub.service.AccountEvents.record(login.userId(), "twostep.failed");
                if (tried.attempts() >= MAX_CODE_ATTEMPTS) {
                    request.getSession().removeAttribute(PENDING);
                    response.sendRedirect(request.getContextPath() + "/login?notice=twostep-tries");
                    return;
                }
                request.getSession().setAttribute(PENDING, tried);
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                request.setAttribute("errors", java.util.Map.of("code", "error.twostep.code"));
                showTwoStep(request, response);
                return;
            }
            request.getSession().removeAttribute(PENDING);
            // Read again: the account may have been blocked in the meantime, and the session needs the hash.
            User user = authService.findWithPassword(login.userId());
            if (user == null) {
                response.sendRedirect(request.getContextPath() + "/login?notice=twostep");
                return;
            }
            finishLogin(request, response, user, login.adding() && SessionUtil.currentUser(request) != null,
                    login.remember(), login.jobId());
        } catch (SQLException e) {
            throw new ServletException("Login failed because of a database error.", e);
        }
    }

    private void showTwoStep(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        CsrfUtil.prepareToken(request);
        LanguageUtil.choose(request, response);
        noStore(response);
        request.getRequestDispatcher(TWO_STEP_VIEW).forward(request, response);
    }

    /**
     * Adds another account to this browser session and makes it the active
     * one. The accounts before stay in the list, and "Remember me" stays as it
     * was. A new session is started all the same (SessionUtil.signInKeeping).
     */
    private void addAccount(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException, SQLException {
        if (isFull(request) && SessionUtil.account(request, user.getUserId()) == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("formError", "account.error.full");
            showLogin(request, response);
            return;
        }
        SessionUtil.signInKeeping(request, user);
        welcomeBack(request, user);
        deviceService.start(request, user.getUserId(), false);
        LOG.info("Account added to the session, user_id=" + user.getUserId());
        com.sirahub.service.AccountEvents.record(user.getUserId(), "login");
        response.sendRedirect(startPage(request));
    }

    /** After a hibernated account signed in (and so came back), the next member page says so once. */
    private static void welcomeBack(HttpServletRequest request, User user) {
        if (user.isHibernated()) {
            request.getSession().setAttribute("sirahub.flash", "reactivated");
            LOG.info("Hibernated account reactivated by signing in, user_id=" + user.getUserId());
        }
    }

    /** "Add account": a signed-in user signs into one more account. Without a session it is a normal login. */
    private static boolean isAddMode(HttpServletRequest request) {
        boolean adding = "1".equals(request.getParameter("add")) && SessionUtil.currentUser(request) != null;
        request.setAttribute("addMode", adding);
        return adding;
    }

    private static boolean isFull(HttpServletRequest request) {
        return SessionUtil.accounts(request).size() >= SessionUtil.MAX_ACCOUNTS;
    }

    private void logout(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        SessionUser user = SessionUtil.currentUser(request);
        if (user != null && !CsrfUtil.isValid(request)) {
            response.sendRedirect(startPage(request));
            return;
        }
        if (user != null) {
            LOG.info("Logout, user_id=" + user.getUserId());
            com.sirahub.service.AccountEvents.record(user.getUserId(), "logout");
            Presence.leave(user.getUserId());
        }
        RememberMe.forget(request, response);
        try {
            // Every account of this browser is signed out, so none of its devices stays in the list.
            deviceService.signOutHere(request);
        } catch (SQLException e) {
            throw new ServletException("Logout failed because of a database error.", e);
        }
        SessionUtil.signOut(request);
        // Back to the public homepage.
        response.sendRedirect(request.getContextPath() + "/");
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
            com.sirahub.service.AccountEvents.record(user.getUserId(), "registered");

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

    /** The first page of a user: their own dashboard. Visitors who are not logged in get the public homepage. */
    static String startPage(HttpServletRequest request) {
        SessionUser user = SessionUtil.currentUser(request);
        String page = "/";
        if (user != null && user.isAdmin()) {
            page = "/admin";
        } else if (user != null && user.isEmployer()) {
            page = "/employer";
        } else if (user != null && user.isHrManager()) {
            page = "/hr";
        } else if (user != null && user.isJobSeeker()) {
            page = "/seeker";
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
