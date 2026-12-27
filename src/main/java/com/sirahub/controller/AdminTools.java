package com.sirahub.controller;

import jakarta.servlet.http.HttpServletRequest;

/** Small helpers shared by the Admin's pages. */
final class AdminTools {

    /** Longest search text that is used. */
    private static final int MAX_QUERY = 100;

    private AdminTools() {
    }

    /** A whole number above 0, or 0 when the parameter is missing or not a number. */
    static int number(HttpServletRequest request, String name) {
        try {
            return Math.max(0, Integer.parseInt(request.getParameter(name)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** A short search text without control characters, never null. */
    static String text(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null) {
            return "";
        }
        value = value.replaceAll("\\p{Cntrl}", " ").trim().replaceAll(" {2,}", " ");
        return value.codePointCount(0, value.length()) > MAX_QUERY
                ? value.substring(0, value.offsetByCodePoints(0, MAX_QUERY)) : value;
    }
}
