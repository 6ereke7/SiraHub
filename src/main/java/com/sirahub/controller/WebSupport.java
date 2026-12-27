package com.sirahub.controller;

import com.sirahub.service.CvStorage;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** What the servlets for profiles and applications have in common. */
final class WebSupport {

    /**
     * The largest form a servlet accepts. It is above the limit for a CV, so a
     * file that is a little too large gets a message and the other input is kept.
     */
    static final long MAX_FORM_BYTES = 20L * 1024 * 1024;

    private WebSupport() {
    }

    static void show(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        LanguageUtil.choose(request, response);
        try {
            MemberNav.page(request);
        } catch (java.sql.SQLException e) {
            throw new ServletException("The menu of the page could not be loaded because of a database error.", e);
        }
        request.getRequestDispatcher(view).forward(request, response);
    }

    /** A search text from the request: trimmed, at most 100 characters, "" when missing. */
    static String query(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null) {
            return "";
        }
        String text = value.strip();
        return text.length() > 100 ? text.substring(0, 100) : text;
    }

    /** One text of the messages files in the reader's language, for answers that are not pages. */
    static String text(HttpServletRequest request, String key) {
        java.util.ResourceBundle bundle = java.util.ResourceBundle.getBundle("i18n.messages",
                java.util.Locale.forLanguageTag(LanguageUtil.current(request)));
        return bundle.containsKey(key) ? bundle.getString(key) : key;
    }

    static Map<String, String> read(HttpServletRequest request, List<String> fields) {
        Map<String, String> form = new LinkedHashMap<>();
        for (String field : fields) {
            String value = request.getParameter(field);
            form.put(field, value == null ? "" : value);
        }
        return form;
    }

    /** Reads a whole number above 0. Anything else is 0, which no record has. */
    static int number(HttpServletRequest request, String name) {
        try {
            return Math.max(0, Integer.parseInt(request.getParameter(name)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Checks the size of the form and its CSRF token. If something is wrong,
     * the page shows a message. Call this before reading any field.
     */
    static boolean isRefused(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (isUpload(request)) {
            try {
                request.getParts();
            } catch (IllegalStateException e) {
                response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
                request.setAttribute("formError", "error.cv.size");
                return true;
            }
        }
        if (!CsrfUtil.isValid(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute("formError", "error.form.expired");
            return true;
        }
        return false;
    }

    /** Shows the errors next to their fields. */
    static void refuse(HttpServletRequest request, HttpServletResponse response, ValidationException e) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        request.setAttribute("errors", e.getFieldErrors());
        request.setAttribute("formError", "register.fix");
    }

    /** Returns the chosen CV file, or null if none was chosen. */
    static Part uploadedCv(HttpServletRequest request) throws ServletException, IOException {
        Part part = isUpload(request) ? request.getPart("cv") : null;
        boolean chosen = part != null && part.getSubmittedFileName() != null
                && !part.getSubmittedFileName().isBlank();
        return chosen ? part : null;
    }

    /**
     * Sends a stored CV as a download, so the browser never runs or shows it
     * as a part of SiraHub. The caller has checked that the reader may see it.
     */
    static void sendCv(HttpServletResponse response, String storedName, String personName) throws IOException {
        Path file = CvStorage.find(storedName);
        if (file == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String type = CvStorage.extension(storedName);
        String name = "CV " + personName.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "") + "." + type;
        response.setContentType(CvStorage.contentType(storedName));
        response.setContentLengthLong(Files.size(file));
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Content-Disposition", "attachment; filename=\"CV." + type + "\"; filename*=UTF-8''"
                + URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20").replace("*", "%2A"));
        Files.copy(file, response.getOutputStream());
    }

    private static boolean isUpload(HttpServletRequest request) {
        String type = request.getContentType();
        return type != null && type.toLowerCase(Locale.ROOT).startsWith("multipart/form-data");
    }
}
