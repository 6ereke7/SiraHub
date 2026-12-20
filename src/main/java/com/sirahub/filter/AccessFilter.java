package com.sirahub.filter;

import com.sirahub.model.Role;
import com.sirahub.model.SessionUser;
import com.sirahub.model.User;
import com.sirahub.service.AuthService;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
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
    private static final Map<String, Set<Role>> PROTECTED_AREAS = Map.of(
            "/admin", Set.of(Role.ADMIN),
            "/employer", Set.of(Role.EMPLOYER),
            "/seeker", Set.of(Role.JOB_SEEKER),
            "/hr", Set.of(Role.HR_MANAGER),
            "/account", Set.of(Role.values()));

    /** The vacancy in the address of the form to apply. Only digits, because it goes into another address. */
    private static final Pattern JOB_PARAMETER = Pattern.compile("(?:^|&)job=([0-9]{1,9})(?:&|$)");

    private final transient AuthService authService = new AuthService();

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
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

        SessionUser user = SessionUtil.currentUser(request);
        if (user != null) {
            // The header shows the name and the logout form on every page.
            request.setAttribute("currentUser", user);
            CsrfUtil.prepareToken(request);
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
            } else {
                SessionUtil.signIn(request, user);
                LOG.info("Login with Remember me, user_id=" + user.getUserId());
            }
        } catch (SQLException e) {
            // The page can still be shown to a visitor who is not signed in.
            LOG.log(Level.WARNING, "The Remember me cookie could not be checked.", e);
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
