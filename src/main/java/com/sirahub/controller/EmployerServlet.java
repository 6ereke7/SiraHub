package com.sirahub.controller;

import com.sirahub.model.Company;
import com.sirahub.model.Job;
import com.sirahub.model.SessionUser;
import com.sirahub.service.ApplicationService;
import com.sirahub.service.CompanyService;
import com.sirahub.service.JobService;
import com.sirahub.service.ValidationException;
import com.sirahub.service.WorkDashboardService;
import com.sirahub.service.VacancyService;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/**
 * The Employer area (FR-20, FR-21, FR-23 to FR-25). AccessFilter lets only
 * Employers in and reads their company from the database on every request.
 *
 * GET       /employer                  the company's vacancies
 * GET       /employer/company          the company profile
 * GET, POST /employer/company/edit     changes the profile
 * GET       /employer/vacancy?id=      one vacancy
 * GET, POST /employer/vacancy/new      adds a vacancy
 * GET, POST /employer/vacancy/edit?id= changes a vacancy
 * POST      /employer/vacancy/close    closes a vacancy
 *
 * Applications are in EmployerApplicationServlet.
 */
@WebServlet(name = "EmployerServlet", urlPatterns = {"/employer", "/employer/*"})
public class EmployerServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(EmployerServlet.class.getName());

    private static final String VIEWS = "/WEB-INF/views/employer/";

    private static final List<String> COMPANY_FIELDS = List.of("companyName", "industry", "description",
            "website", "email", "phone", "address", "city");
    private static final List<String> VACANCY_FIELDS = List.of("title", "category", "type", "location", "openings",
            "deadline", "salaryMin", "salaryMax", "description", "responsibilities", "requirements",
            "experience", "education");

    private final transient CompanyService companyService = new CompanyService();
    private final transient VacancyService vacancyService = new VacancyService();
    private final transient JobService jobService = new JobService();
    private final transient ApplicationService applicationService = new ApplicationService();
    private final transient WorkDashboardService dashboardService = new WorkDashboardService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            String path = path(request);
            Company company = company(request);
            request.setAttribute("company", company);

            if (company == null && !"/company/edit".equals(path)) {
                // Without a company there is nothing to show yet.
                response.sendRedirect(address(request, "/company/edit"));
                return;
            }
            switch (path) {
                case "" -> showHome(request, response, company);
                case "/jobs" -> showJobs(request, response, company);
                case "/search" -> showSearch(request, response, company);
                case "/company" -> show(request, response, "company.jsp");
                case "/company/edit" -> showCompanyForm(request, response,
                        company == null ? new LinkedHashMap<>() : companyService.toForm(company));
                case "/vacancy" -> showVacancy(request, response, company);
                case "/vacancy/new" -> showNewVacancy(request, response, company);
                case "/vacancy/edit" -> showEditVacancy(request, response, company);
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("The Employer area could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            String path = path(request);
            Company company = company(request);
            request.setAttribute("company", company);

            if (company == null && !"/company/edit".equals(path)) {
                response.sendRedirect(address(request, "/company/edit"));
                return;
            }
            switch (path) {
                case "/company/edit" -> saveCompany(request, response);
                case "/vacancy/new" -> createVacancy(request, response, company);
                case "/vacancy/edit" -> updateVacancy(request, response, company);
                case "/vacancy/close" -> closeVacancy(request, response, company);
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("The change could not be saved because of a database error.", e);
        }
    }

    /** The dashboard: summary cards, the newest applications and the applications per day. */
    private void showHome(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        int range = number(request, "range");
        request.setAttribute("dashboard", dashboardService.employer(company.getCompanyId(), range));
        request.setAttribute("range", WorkDashboardService.RANGES.contains(range) ? range
                : WorkDashboardService.DEFAULT_RANGE);
        show(request, response, "home.jsp");
    }

    /** My Jobs: the vacancies of the company and how many are in each state (FR-23 to FR-25). */
    private void showJobs(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        request.setAttribute("stateCounts", vacancyService.countByState(company.getCompanyId()));
        request.setAttribute("vacancies", vacancyService.findPage(company.getCompanyId(), number(request, "page")));
        request.setAttribute("applicationCounts", applicationService.countByVacancy(company.getCompanyId()));
        show(request, response, "jobs.jsp");
    }

    /** The search box of the top bar: the company's vacancies and applications. */
    private void showSearch(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        String query = WebSupport.query(request, "q");
        request.setAttribute("query", query);
        if (!query.isEmpty()) {
            request.setAttribute("found", dashboardService.search(company.getCompanyId(), query));
        }
        show(request, response, "search.jsp");
    }

    private void saveCompany(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        Map<String, String> form = read(request, COMPANY_FIELDS);
        if (isFormExpired(request, response)) {
            showCompanyForm(request, response, form);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        try {
            companyService.save(user.getUserId(), user.getCompanyId(), form);
            LOG.info("Company profile saved, user_id=" + user.getUserId());
            response.sendRedirect(address(request, "/company?notice=saved"));
        } catch (ValidationException e) {
            refuse(request, response, e);
            showCompanyForm(request, response, form);
        }
    }

    private void showCompanyForm(HttpServletRequest request, HttpServletResponse response, Map<String, String> form)
            throws ServletException, IOException {
        request.setAttribute("form", form);
        show(request, response, "company-form.jsp");
    }

    private void showVacancy(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        Job vacancy = vacancyService.find(company.getCompanyId(), number(request, "id"));
        if (vacancy == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        showVacancy(request, response, vacancy);
    }

    private void showVacancy(HttpServletRequest request, HttpServletResponse response, Job vacancy)
            throws ServletException, IOException, SQLException {
        request.setAttribute("vacancy", vacancy);
        request.setAttribute("rejection", vacancyService.findRejection(vacancy));
        request.setAttribute("applicationCounts", applicationService.countByVacancy(vacancy.getCompanyId()));
        show(request, response, "vacancy.jsp");
    }

    private void showNewVacancy(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        if (company.isSuspended()) {
            response.sendRedirect(address(request, ""));
            return;
        }
        Map<String, String> form = new LinkedHashMap<>();
        form.put("openings", "1");
        showVacancyForm(request, response, form);
    }

    private void createVacancy(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        Map<String, String> form = read(request, VACANCY_FIELDS);
        if (isFormExpired(request, response)) {
            showVacancyForm(request, response, form);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        try {
            int jobId = vacancyService.create(company.getCompanyId(), user.getUserId(), form);
            if (jobId == 0) {
                response.sendRedirect(address(request, ""));
                return;
            }
            LOG.info("New vacancy, job_id=" + jobId + ", user_id=" + user.getUserId());
            response.sendRedirect(address(request, "/vacancy?id=" + jobId + "&notice=created"));
        } catch (ValidationException e) {
            refuse(request, response, e);
            showVacancyForm(request, response, form);
        }
    }

    private void showEditVacancy(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        Job vacancy = vacancyService.find(company.getCompanyId(), number(request, "id"));
        if (vacancy == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } else if (!vacancy.isEditable() || company.isSuspended()) {
            response.sendRedirect(address(request, "/vacancy?id=" + vacancy.getJobId()));
        } else {
            request.setAttribute("vacancy", vacancy);
            request.setAttribute("rejection", vacancyService.findRejection(vacancy));
            showVacancyForm(request, response, VacancyService.toForm(vacancy));
        }
    }

    private void updateVacancy(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        Job vacancy = vacancyService.find(company.getCompanyId(), number(request, "id"));
        if (vacancy == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("vacancy", vacancy);
        request.setAttribute("rejection", vacancyService.findRejection(vacancy));
        Map<String, String> form = read(request, VACANCY_FIELDS);
        if (isFormExpired(request, response)) {
            showVacancyForm(request, response, form);
            return;
        }
        String page = "/vacancy?id=" + vacancy.getJobId();
        try {
            VacancyService.UpdateResult result = vacancyService.update(company.getCompanyId(),
                    SessionUtil.currentUser(request).getUserId(), vacancy.getJobId(), form);
            if (result == VacancyService.UpdateResult.SAVED) {
                LOG.info("Vacancy changed, job_id=" + vacancy.getJobId());
            }
            response.sendRedirect(address(request, page + "&notice=" + result.name().toLowerCase(Locale.ROOT)));
        } catch (ValidationException e) {
            refuse(request, response, e);
            showVacancyForm(request, response, form);
        }
    }

    private void closeVacancy(HttpServletRequest request, HttpServletResponse response, Company company)
            throws IOException, SQLException, ServletException {
        Job vacancy = vacancyService.find(company.getCompanyId(), number(request, "id"));
        if (vacancy == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (isFormExpired(request, response)) {
            showVacancy(request, response, vacancy);
            return;
        }
        boolean closed = vacancyService.close(company.getCompanyId(), vacancy.getJobId());
        if (closed) {
            LOG.info("Vacancy closed, job_id=" + vacancy.getJobId());
        }
        response.sendRedirect(address(request,
                "/vacancy?id=" + vacancy.getJobId() + (closed ? "&notice=closed" : "&notice=locked")));
    }

    private void showVacancyForm(HttpServletRequest request, HttpServletResponse response, Map<String, String> form)
            throws ServletException, IOException, SQLException {
        request.setAttribute("form", form);
        request.setAttribute("categories", jobService.findCategories());
        request.setAttribute("employmentTypes", VacancyService.EMPLOYMENT_TYPES);
        request.setAttribute("today", LocalDate.now());
        show(request, response, "vacancy-form.jsp");
    }

    private static void show(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        WebSupport.show(request, response, VIEWS + view);
    }

    private static void refuse(HttpServletRequest request, HttpServletResponse response, ValidationException e) {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        request.setAttribute("errors", e.getFieldErrors());
        request.setAttribute("formError", "register.fix");
    }

    /** Checks the CSRF token. If it is wrong, the page shows a message and the input is kept. */
    private static boolean isFormExpired(HttpServletRequest request, HttpServletResponse response) {
        if (CsrfUtil.isValid(request)) {
            return false;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        request.setAttribute("formError", "error.form.expired");
        return true;
    }

    /** The Employer's own company. Its id never comes from the request. */
    private Company company(HttpServletRequest request) throws SQLException {
        return companyService.find(SessionUtil.currentUser(request).getCompanyId());
    }

    private static Map<String, String> read(HttpServletRequest request, List<String> fields) {
        Map<String, String> form = new LinkedHashMap<>();
        for (String field : fields) {
            String value = request.getParameter(field);
            form.put(field, value == null ? "" : value);
        }
        return form;
    }

    /** Reads a whole number above 0. Anything else is 0, which no record has. */
    private static int number(HttpServletRequest request, String name) {
        try {
            return Math.max(0, Integer.parseInt(request.getParameter(name)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String path(HttpServletRequest request) {
        String path = request.getPathInfo();
        return path == null || "/".equals(path) ? "" : path;
    }

    private static String address(HttpServletRequest request, String path) {
        return request.getContextPath() + "/employer" + path;
    }
}
