package com.sirahub.util;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * Chooses the language of a page: English, or Amharic when the visitor picks it.
 * The choice arrives as the "lang" parameter and is remembered in a cookie.
 * The texts are in src/main/resources/i18n.
 */
public final class LanguageUtil {

    private static final List<String> LANGUAGES = List.of("en", "am");
    private static final String COOKIE_NAME = "sirahub.lang";
    private static final int ONE_YEAR_IN_SECONDS = 365 * 24 * 60 * 60;

    private LanguageUtil() {
    }

    /**
     * Sets the request attribute "lang" to "en" or "am": the language just
     * picked, the remembered one, or English.
     */
    public static void choose(HttpServletRequest request, HttpServletResponse response) {
        // The same address can be in either language, so shared caches must keep both.
        response.setHeader("Vary", "Cookie");

        String picked = request.getParameter("lang");
        if (picked != null && LANGUAGES.contains(picked)) {
            Cookie cookie = new Cookie(COOKIE_NAME, picked);
            cookie.setPath(request.getContextPath() + "/");
            cookie.setMaxAge(ONE_YEAR_IN_SECONDS);
            cookie.setHttpOnly(true);
            cookie.setSecure(request.isSecure());
            response.addCookie(cookie);
            request.setAttribute("lang", picked);
        } else {
            request.setAttribute("lang", remembered(request));
        }
    }

    private static String remembered(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (COOKIE_NAME.equals(cookie.getName()) && LANGUAGES.contains(cookie.getValue())) {
                    return cookie.getValue();
                }
            }
        }
        return LANGUAGES.get(0);
    }
}
