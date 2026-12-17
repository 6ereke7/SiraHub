package com.sirahub.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * CSRF protection for POST forms (NFR-04).
 *
 * Each session gets one random token. Every form sends it back in a hidden
 * field named {@value #PARAMETER}, and the servlet checks it before changing
 * anything.
 */
public final class CsrfUtil {

    /** Name of the hidden form field and of the request attribute JSPs read. */
    public static final String PARAMETER = "csrfToken";

    private static final String SESSION_KEY = "sirahub.csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfUtil() {
    }

    /**
     * Returns the session's token, creating the session and token if needed,
     * and exposes it to the JSP as the request attribute {@value #PARAMETER}.
     */
    public static String prepareToken(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        String token = (String) session.getAttribute(SESSION_KEY);
        if (token == null) {
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            session.setAttribute(SESSION_KEY, token);
        }
        request.setAttribute(PARAMETER, token);
        return token;
    }

    /** True only if the request carries the token of its existing session. */
    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        String expected = (String) session.getAttribute(SESSION_KEY);
        String actual = request.getParameter(PARAMETER);
        if (expected == null || actual == null) {
            return false;
        }
        // Constant-time comparison, so timing reveals nothing about the token.
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }
}
