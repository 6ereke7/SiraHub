package com.sirahub.controller;

import com.sirahub.model.JobCategory;
import com.sirahub.service.JobService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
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
 * "category" or "page" it shows search results in the same section.
 */
@WebServlet(name = "HomeServlet", urlPatterns = "")
public class HomeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(HomeServlet.class.getName());

    private static final String HOME_VIEW = "/WEB-INF/views/home.jsp";
    private static final int FEATURED_JOBS = 4;
    private static final int MAX_SEARCH_LENGTH = 100;

    private final transient JobService jobService = new JobService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String keyword = searchText(request.getParameter("q"));
        String location = searchText(request.getParameter("location"));
        Integer categoryId = positiveNumber(request.getParameter("category"));
        Integer page = positiveNumber(request.getParameter("page"));
        boolean searching = request.getParameter("q") != null || request.getParameter("location") != null
                || categoryId != null || page != null;

        request.setAttribute("q", keyword);
        request.setAttribute("location", location);
        request.setAttribute("searching", searching);
        try {
            List<JobCategory> categories = jobService.findCategories();
            request.setAttribute("categories", categories);
            request.setAttribute("selectedCategory", findCategory(categories, categoryId));
            request.setAttribute("openJobs", jobService.countOpen());
            if (searching) {
                request.setAttribute("results",
                        jobService.search(keyword, location, categoryId, page == null ? 1 : page));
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
