package com.sirahub.controller;

import com.sirahub.model.JobCategory;
import com.sirahub.service.JobService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The public home page, at the root address of the application.
 *
 * Without parameters it shows the newest open vacancies. With "q", "location",
 * "category", "type" or "page" it shows search results in the same section.
 *
 * The page is in English unless the visitor picks Amharic. The choice is sent as
 * "lang" and remembered in a cookie.
 */
@WebServlet(name = "HomeServlet", urlPatterns = "")
public class HomeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(HomeServlet.class.getName());

    private static final String HOME_VIEW = "/WEB-INF/views/home.jsp";
    private static final int FEATURED_JOBS = 4;
    private static final int MAX_SEARCH_LENGTH = 100;

    /** The same values as jobs.employment_type in the database. */
    private static final List<String> EMPLOYMENT_TYPES =
            List.of("Full-time", "Part-time", "Contract", "Internship");

    private static final List<String> LANGUAGES = List.of("en", "am");
    private static final String LANGUAGE_COOKIE = "sirahub.lang";
    private static final int ONE_YEAR_IN_SECONDS = 365 * 24 * 60 * 60;

    private final transient JobService jobService = new JobService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String keyword = searchText(request.getParameter("q"));
        String location = searchText(request.getParameter("location"));
        Integer categoryId = positiveNumber(request.getParameter("category"));
        Integer page = positiveNumber(request.getParameter("page"));
        String type = request.getParameter("type");
        if (!EMPLOYMENT_TYPES.contains(String.valueOf(type))) {
            type = "";
        }
        boolean searching = request.getParameter("q") != null || request.getParameter("location") != null
                || categoryId != null || page != null || !type.isEmpty();

        request.setAttribute("lang", chooseLanguage(request, response));
        request.setAttribute("q", keyword);
        request.setAttribute("location", location);
        request.setAttribute("type", type);
        request.setAttribute("employmentTypes", EMPLOYMENT_TYPES);
        request.setAttribute("searching", searching);
        try {
            List<JobCategory> categories = jobService.findCategories();
            request.setAttribute("categories", categories);
            request.setAttribute("selectedCategory", findCategory(categories, categoryId));
            request.setAttribute("openJobs", jobService.countOpen());
            if (searching) {
                request.setAttribute("results",
                        jobService.search(keyword, location, categoryId, type, page == null ? 1 : page));
            } else {
                request.setAttribute("featuredJobs", jobService.findNewest(FEATURED_JOBS));
            }
        } catch (SQLException | IllegalStateException e) {
            // The rest of the page still works, so show it with a short notice.
            LOG.log(Level.SEVERE, "The home page could not load vacancies.", e);
            request.setAttribute("jobsUnavailable", true);
        }
        request.getRequestDispatcher(HOME_VIEW).forward(request, response);
    }

    /** Returns "en" or "am": the language just picked, the remembered one, or English. */
    private static String chooseLanguage(HttpServletRequest request, HttpServletResponse response) {
        // The same address can be in either language, so shared caches must keep both.
        response.setHeader("Vary", "Cookie");

        String picked = request.getParameter("lang");
        if (picked != null && LANGUAGES.contains(picked)) {
            Cookie cookie = new Cookie(LANGUAGE_COOKIE, picked);
            cookie.setPath(request.getContextPath() + "/");
            cookie.setMaxAge(ONE_YEAR_IN_SECONDS);
            cookie.setHttpOnly(true);
            cookie.setSecure(request.isSecure());
            response.addCookie(cookie);
            return picked;
        }
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (LANGUAGE_COOKIE.equals(cookie.getName()) && LANGUAGES.contains(cookie.getValue())) {
                    return cookie.getValue();
                }
            }
        }
        return LANGUAGES.get(0);
    }

    private static JobCategory findCategory(List<JobCategory> categories, Integer id) {
        for (JobCategory category : categories) {
            if (id != null && category.getCategoryId() == id) {
                return category;
            }
        }
        return null;
    }

    /** Trims search text and limits its length. */
    private static String searchText(String value) {
        if (value == null) {
            return "";
        }
        String text = value.strip();
        return text.length() <= MAX_SEARCH_LENGTH ? text : text.substring(0, MAX_SEARCH_LENGTH);
    }

    /** Reads a whole number above 0. Anything else counts as "not given". */
    private static Integer positiveNumber(String value) {
        try {
            int number = Integer.parseInt(value);
            return number > 0 ? number : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
