package com.sirahub.filter;

import com.sirahub.model.Role;
import com.sirahub.model.SessionUser;
import com.sirahub.model.User;
import com.sirahub.model.UserSettings;
import com.sirahub.service.AuthService;
import com.sirahub.service.SettingsService;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
import com.sirahub.util.Presence;
import com.sirahub.util.RememberMe;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lets only the right roles open the protected parts of SiraHub (FR-08, NFR-05).
 *
 * To protect a new area, add its address and roles to PROTECTED_AREAS. Pages
 * must still check ownership themselves, for example that a vacancy belongs to
 * the employer's own company.
 */
@WebFilter(filterName = "AccessFilter", urlPatterns = "/*")
public class AccessFilter extends HttpFilter {

    private static final long serialVersionUID = 1L;

    private static final Logger LOG = Logger.getLogger(AccessFilter.class.getName());

    private static final String DENIED_VIEW = "/WEB-INF/views/auth/denied.jsp";

    /** Address of each protected area, and the roles that may open it. */
    private static final Map<String, Set<Role>> PROTECTED_AREAS = Map.ofEntries(
            Map.entry("/admin", Set.of(Role.ADMIN)),
            Map.entry("/employer", Set.of(Role.EMPLOYER)),
            Map.entry("/seeker", Set.of(Role.JOB_SEEKER)),
            Map.entry("/hr", Set.of(Role.HR_MANAGER)),
            Map.entry("/account", Set.of(Role.values())),
            Map.entry("/member", Set.of(Role.values())),
            Map.entry("/network", Set.of(Role.JOB_SEEKER, Role.EMPLOYER, Role.HR_MANAGER)),
            Map.entry("/messages", Set.of(Role.JOB_SEEKER, Role.EMPLOYER, Role.HR_MANAGER)),
            Map.entry("/notifications", Set.of(Role.values())),
            Map.entry("/posts", Set.of(Role.JOB_SEEKER, Role.EMPLOYER, Role.HR_MANAGER)),
            Map.entry("/groups", Set.of(Role.JOB_SEEKER, Role.EMPLOYER, Role.HR_MANAGER)),
            Map.entry("/events", Set.of(Role.JOB_SEEKER, Role.EMPLOYER, Role.HR_MANAGER)),
            Map.entry("/help", Set.of(Role.values())),
            Map.entry("/settings", Set.of(Role.values())),
            Map.entry("/announcements", Set.of(Role.values())));

    /** The vacancy in the address of the form to apply. Only digits, because it goes into another address. */
    private static final Pattern JOB_PARAMETER = Pattern.compile("(?:^|&)job=([0-9]{1,9})(?:&|$)");

    private final transient AuthService authService = new AuthService();
    private final transient SettingsService settingsService = new SettingsService();
    private final transient com.sirahub.service.DeviceService deviceService = new com.sirahub.service.DeviceService();

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // The address and browser of this request, for the account activity log (FR-44).
        com.sirahub.service.AccountEvents.begin(request);
        try {
            filter(request, response, chain);
        } finally {
            com.sirahub.service.AccountEvents.end();
        }
    }

    private void filter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        String path = path(request);
        if (path.startsWith("/assets/")) {
            chain.doFilter(request, response);
            return;
        }

        if (SessionUtil.currentUser(request) == null && "GET".equals(request.getMethod())) {
            signInRemembered(request, response);
        }

        Set<Role> allowedRoles = allowedRoles(path);
        if (allowedRoles != null) {
            checkAccount(request);
        }
        if (!checkDevice(request) && allowedRoles != null && SessionUtil.currentUser(request) == null) {
            response.sendRedirect(request.getContextPath() + "/login?notice=device");
            return;
        }

        SessionUser user = SessionUtil.currentUser(request);
        if (user != null) {
            // The header shows the name and the logout form on every page.
            request.setAttribute("currentUser", user);
            // The other accounts of this browser session, for the account menu.
            request.setAttribute("sessionAccounts", SessionUtil.accounts(request));
            CsrfUtil.prepareToken(request);
            UserSettings settings = settingsOf(request, user);
            request.setAttribute("userSettings", settings);
            // Settings > Visibility > Active status: others see the member online only if allowed.
            if (settings.isShowOnline()) {
                Presence.touch(user.getUserId());
            } else {
                Presence.leave(user.getUserId());
            }
        }
        if (user != null || allowedRoles != null) {
            // After logout, the Back button must not show these pages again.
            response.setHeader("Cache-Control", "no-store");
        }

        if (allowedRoles == null || user != null && allowedRoles.contains(user.getRole())) {
            chain.doFilter(request, response);
        } else if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login?notice=required" + chosenVacancy(request, path));
        } else {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            LanguageUtil.choose(request, response);
            request.getRequestDispatcher(DENIED_VIEW).forward(request, response);
        }
    }

    /**
     * The account's Settings, kept in the session. On the first page after
     * signing in, the language chosen in Settings is used; a language picked
     * later in the menu becomes the account's language, if it has one.
     */
    private UserSettings settingsOf(HttpServletRequest request, SessionUser user) throws ServletException {
        try {
            UserSettings settings = SessionUtil.settings(request);
            String picked = LanguageUtil.picked(request);
            if (settings == null || settings.getUserId() != user.getUserId()) {
                settings = settingsService.load(user.getUserId());
                SessionUtil.storeSettings(request, settings);
                if (picked == null) {
                    LanguageUtil.prefer(request, settings.getLanguage());
                }
            }
            if (picked != null && settings.getLanguage() != null && !picked.equals(settings.getLanguage())) {
                settings.setLanguage(picked);
                settingsService.save(settings);
                SessionUtil.storeSettings(request, settings);
            }
            return settings;
        } catch (SQLException e) {
            throw new ServletException("The settings could not be loaded because of a database error.", e);
        }
    }

    /** Starts a new session for a visitor who ticked "Remember me" at an earlier login. */
    private void signInRemembered(HttpServletRequest request, HttpServletResponse response) {
        String cookie = RememberMe.read(request);
        if (cookie == null) {
            return;
        }
        try {
            User user = authService.findRememberedUser(cookie);
            if (user == null) {
                RememberMe.forget(request, response);
                return;
            }
            SessionUtil.signIn(request, user);
            // The cookie's device must not have been signed out in Settings.
            if (deviceService.resume(request, user.getUserId(), RememberMe.deviceToken(cookie))) {
                LOG.info("Login with Remember me, user_id=" + user.getUserId());
                com.sirahub.service.AccountEvents.record(user.getUserId(), "login.remembered");
            } else {
                SessionUtil.signOut(request);
                RememberMe.forget(request, response);
            }
        } catch (SQLException e) {
            // The page can still be shown to a visitor who is not signed in.
            LOG.log(Level.WARNING, "The Remember me cookie could not be checked.", e);
        }
    }

    /**
     * Checks that the active account's device on this browser was not signed out
     * from another device (Settings > Security > Signed-in devices). If it was,
     * that account leaves this session; another account of the session may take over.
     *
     * @return false if the active account was signed out here
     */
    private boolean checkDevice(HttpServletRequest request) throws ServletException {
        SessionUser user = SessionUtil.currentUser(request);
        if (user == null) {
            return true;
        }
        try {
            if (deviceService.check(request, user.getUserId())) {
                return true;
            }
            LOG.info("Device signed out from another device, user_id=" + user.getUserId());
            SessionUtil.forget(request, user.getUserId());
            com.sirahub.controller.AccountServlet.switchToNext(request, authService);
            return false;
        } catch (SQLException e) {
            throw new ServletException("The device could not be checked because of a database error.", e);
        }
    }

    /**
     * Reads the account again, so blocking a user or changing the role takes
     * effect at the next click and not only at the next login (FR-09).
     */
    private void checkAccount(HttpServletRequest request) throws ServletException {
        SessionUser user = SessionUtil.currentUser(request);
        if (user == null) {
            return;
        }
        try {
            User account = authService.findActiveUser(user.getUserId());
            if (account == null) {
                SessionUtil.signOut(request);
            } else {
                SessionUtil.refresh(request, account);
            }
        } catch (SQLException e) {
            throw new ServletException("The account could not be checked because of a database error.", e);
        }
    }

    /**
     * The vacancy that a visitor wants to apply for, so AuthServlet can bring
     * them back to it. It is read from the address itself, not with
     * getParameter, which would first receive a whole uploaded file.
     */
    private static String chosenVacancy(HttpServletRequest request, String path) {
        if (!"/seeker/apply".equals(path) || request.getQueryString() == null) {
            return "";
        }
        Matcher job = JOB_PARAMETER.matcher(request.getQueryString());
        return job.find() ? "&job=" + job.group(1) : "";
    }

    /** Returns the roles for a protected address, or null when the page is public. */
    private static Set<Role> allowedRoles(String path) {
        for (Map.Entry<String, Set<Role>> area : PROTECTED_AREAS.entrySet()) {
            if (path.equals(area.getKey()) || path.startsWith(area.getKey() + "/")) {
                return area.getValue();
            }
        }
        return null;
    }

    /** The address inside SiraHub as Tomcat understood it: decoded, without "..". */
    private static String path(HttpServletRequest request) {
        String info = request.getPathInfo();
        return info == null ? request.getServletPath() : request.getServletPath() + info;
    }
}
