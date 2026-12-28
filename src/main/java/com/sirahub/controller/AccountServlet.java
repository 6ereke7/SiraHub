package com.sirahub.controller;

import com.sirahub.model.SavedAccount;
import com.sirahub.model.SessionUser;
import com.sirahub.model.User;
import com.sirahub.service.AccountService;
import com.sirahub.service.AuthService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.Presence;
import com.sirahub.util.RememberMe;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Logger;

/**
 * The account of the signed-in user. AccessFilter lets every role in, but no visitors.
 *
 * GET, POST /account/password  changes the password (FR-07)
 * GET  /account/accounts       the accounts signed into in this browser
 * POST /account/switch         makes another of those accounts the active one
 * POST /account/signout        signs out of one account, the others stay
 *
 * Only accounts signed into with their password in this same session can be
 * switched to. Each switch starts a new session, so nothing of one account
 * (CSRF token, half-filled forms, chosen vacancy) carries over to the other.
 * Pages only ever read the active account.
 */
@WebServlet(name = "AccountServlet",
        urlPatterns = {"/account/password", "/account/accounts", "/account/switch", "/account/signout"})
public class AccountServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(AccountServlet.class.getName());

    private static final String VIEW = "/WEB-INF/views/account/password.jsp";
    private static final String ACCOUNTS_VIEW = "/WEB-INF/views/account/accounts.jsp";

    private final transient AccountService accountService = new AccountService();
    private final transient AuthService authService = new AuthService();
    private final transient com.sirahub.service.DeviceService deviceService = new com.sirahub.service.DeviceService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        switch (request.getServletPath()) {
            case "/account/password" -> WebSupport.show(request, response, VIEW);
            case "/account/accounts" -> showAccounts(request, response);
            // Switching and signing out need the button, so a link on another site cannot do it.
            default -> response.sendRedirect(request.getContextPath() + "/account/accounts");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        switch (request.getServletPath()) {
            case "/account/switch" -> switchAccount(request, response);
            case "/account/signout" -> signOutOf(request, response);
            case "/account/accounts" -> response.sendRedirect(request.getContextPath() + "/account/accounts");
            default -> changePassword(request, response);
        }
    }

    private void changePassword(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (WebSupport.isRefused(request, response)) {
            WebSupport.show(request, response, VIEW);
            return;
        }
        int userId = SessionUtil.currentUser(request).getUserId();
        try {
            accountService.changePassword(userId, request.getParameter("currentPassword"),
                    request.getParameter("password"), request.getParameter("confirmPassword"));
            LOG.info("Password changed, user_id=" + userId);
            com.sirahub.service.AccountEvents.record(userId, "password.changed");
            // Other devices that knew the old password are signed out; this one stays.
            deviceService.revokeOthers(request, userId);
            // Switching back to this account from another one keeps working.
            User changed = authService.findWithPassword(userId);
            if (changed != null) {
                SessionUtil.rememberPassword(request, changed);
            }
            response.sendRedirect(request.getContextPath() + "/account/password?notice=saved");
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            WebSupport.show(request, response, VIEW);
        } catch (SQLException e) {
            throw new ServletException("The password could not be saved because of a database error.", e);
        }
    }

    private void showAccounts(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            MemberNav.prepare(request);
        } catch (SQLException e) {
            throw new ServletException("The accounts page could not be loaded because of a database error.", e);
        }
        request.setAttribute("maxAccounts", SessionUtil.MAX_ACCOUNTS);
        WebSupport.show(request, response, ACCOUNTS_VIEW);
    }

    private void switchAccount(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        String base = request.getContextPath();
        if (!CsrfUtil.isValid(request)) {
            response.sendRedirect(base + "/account/accounts?notice=expired");
            return;
        }
        SessionUser current = SessionUtil.currentUser(request);
        int id = WebSupport.number(request, "id");
        if (id == current.getUserId()) {
            response.sendRedirect(AuthServlet.startPage(request));
            return;
        }
        SavedAccount saved = SessionUtil.account(request, id);
        if (saved == null) {
            // Not an account of this session: nobody can switch to an account by its number.
            response.sendRedirect(base + "/account/accounts?notice=gone");
            return;
        }
        try {
            User user = authService.findSwitchable(saved);
            if (user == null) {
                // Blocked, deactivated or a new password since: the password is needed again.
                SessionUtil.forget(request, id);
                LOG.info("Saved account needs the password again, user_id=" + id);
                response.sendRedirect(base + "/login?add=1&notice=again");
                return;
            }
            SessionUtil.signInKeeping(request, user);
            LOG.info("Account switched, user_id=" + current.getUserId() + " to user_id=" + id);
            response.sendRedirect(AuthServlet.startPage(request));
        } catch (SQLException e) {
            throw new ServletException("The account could not be switched because of a database error.", e);
        }
    }

    /**
     * Signs out of one account. For the active account, the next account of
     * this session that may still log in becomes active; without one, the
     * whole session ends.
     */
    private void signOutOf(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        String base = request.getContextPath();
        if (!CsrfUtil.isValid(request)) {
            response.sendRedirect(base + "/account/accounts?notice=expired");
            return;
        }
        SessionUser current = SessionUtil.currentUser(request);
        int id = WebSupport.number(request, "id");
        if (id != current.getUserId() && SessionUtil.account(request, id) == null) {
            response.sendRedirect(base + "/account/accounts?notice=gone");
            return;
        }
        String cookie = RememberMe.read(request);
        if (cookie != null && RememberMe.userId(cookie) == id) {
            RememberMe.forget(request, response);
        }
        try {
            deviceService.signOutHere(request, id);
        } catch (SQLException e) {
            throw new ServletException("The device could not be signed out because of a database error.", e);
        }
        SessionUtil.forget(request, id);
        LOG.info("Signed out of one account, user_id=" + id);
        if (id != current.getUserId()) {
            response.sendRedirect(base + "/account/accounts?notice=removed");
            return;
        }

        response.sendRedirect(base + (switchToNext(request, authService) ? "/account/accounts?notice=switched" : "/"));
    }

    /**
     * After the active account was signed out of (or hibernated, or closed):
     * the next account of this session that may still log in becomes active.
     * Without one, the whole session ends. The caller has already forgotten
     * the active account.
     *
     * @return true if another account is active now
     */
    public static boolean switchToNext(HttpServletRequest request, AuthService authService) throws ServletException {
        SessionUser current = SessionUtil.currentUser(request);
        if (current != null) {
            Presence.leave(current.getUserId());
        }
        try {
            for (SavedAccount other : List.copyOf(SessionUtil.accounts(request))) {
                User next = authService.findSwitchable(other);
                if (next != null) {
                    SessionUtil.signInKeeping(request, next);
                    LOG.info("Account switched after sign-out, to user_id=" + next.getUserId());
                    return true;
                }
                SessionUtil.forget(request, other.getUserId());
            }
        } catch (SQLException e) {
            throw new ServletException("The next account could not be opened because of a database error.", e);
        }
        SessionUtil.signOut(request);
        return false;
    }
}
