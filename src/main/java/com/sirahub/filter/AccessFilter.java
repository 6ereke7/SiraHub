package com.sirahub.filter;

import com.sirahub.model.Role;
import com.sirahub.model.SessionUser;
import com.sirahub.model.User;
import com.sirahub.service.AuthService;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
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

    private static final String DENIED_VIEW = "/WEB-INF/views/auth/denied.jsp";

    /** Address of each protected area, and the roles that may open it. */
    private static final Map<String, Set<Role>> PROTECTED_AREAS = Map.of(
            "/admin", Set.of(Role.ADMIN));

    private final transient AuthService authService = new AuthService();

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        String path = path(request);
        if (path.startsWith("/assets/")) {
            chain.doFilter(request, response);
            return;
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
            response.sendRedirect(request.getContextPath() + "/login?notice=required");
        } else {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            LanguageUtil.choose(request, response);
            request.getRequestDispatcher(DENIED_VIEW).forward(request, response);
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
