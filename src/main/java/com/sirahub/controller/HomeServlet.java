package com.sirahub.controller;

import com.sirahub.model.JobCategory;
import com.sirahub.service.JobService;
import com.sirahub.util.LanguageUtil;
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
 * "category", "type", "salaryMin", "salaryMax" or "page" it shows search
 * results in the same section.
 *
 * The page is in English or Amharic, see LanguageUtil.
 */
@WebServlet(name = "HomeServlet", urlPatterns = "")
public class HomeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(HomeServlet.class.getName());

    private static final String HOME_VIEW = "/WEB-INF/views/home.jsp";
    private static final int FEATURED_JOBS = 6;
    private static final int MAX_SEARCH_LENGTH = 100;

    /** The largest salary the database can hold in jobs.salary_min and salary_max (DECIMAL(10,2)). */
    private static final int MAX_SALARY = 99_999_999;

    /** The same values as jobs.employment_type in the database. */
    private static final List<String> EMPLOYMENT_TYPES =
            List.of("Full-time", "Part-time", "Contract", "Internship");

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
        // Salary range (FR-11). A range typed the wrong way round is turned round.
        Integer salaryMin = salary(request.getParameter("salaryMin"));
        Integer salaryMax = salary(request.getParameter("salaryMax"));
        if (salaryMin != null && salaryMax != null && salaryMin > salaryMax) {
            Integer lower = salaryMax;
            salaryMax = salaryMin;
            salaryMin = lower;
        }
        boolean searching = request.getParameter("q") != null || request.getParameter("location") != null
                || categoryId != null || page != null || !type.isEmpty() || salaryMin != null || salaryMax != null;

        LanguageUtil.choose(request, response);
        request.setAttribute("q", keyword);
        request.setAttribute("location", location);
        request.setAttribute("type", type);
        // Not "salaryMin": job-card.jspf uses that name for a page variable.
        request.setAttribute("salaryFrom", salaryMin);
        request.setAttribute("salaryTo", salaryMax);
        request.setAttribute("employmentTypes", EMPLOYMENT_TYPES);
        request.setAttribute("searching", searching);
        try {
            List<JobCategory> categories = jobService.findCategories();
            request.setAttribute("categories", categories);
            request.setAttribute("selectedCategory", findCategory(categories, categoryId));
            request.setAttribute("openJobs", jobService.countOpen());
            if (searching) {
                request.setAttribute("results",
                        jobService.search(keyword, location, categoryId, type, salaryMin, salaryMax,
                                page == null ? 1 : page));
            } else {
                request.setAttribute("featuredJobs", jobService.findNewest(FEATURED_JOBS));
                request.setAttribute("hiringCompanies", jobService.countHiringCompanies());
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

    /**
     * Reads a salary in whole birr, 0 or more. Spaces and thousands separators
     * ("25,000") are allowed. Anything else, or an empty field, counts as "not given".
     */
    static Integer salary(String value) {
        if (value == null) {
            return null;
        }
        String digits = value.strip().replace(",", "").replace(" ", "");
        if (digits.isEmpty() || digits.length() > 9 || !digits.chars().allMatch(c -> c >= '0' && c <= '9')) {
            return null;
        }
        return Math.min(Integer.parseInt(digits), MAX_SALARY);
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
