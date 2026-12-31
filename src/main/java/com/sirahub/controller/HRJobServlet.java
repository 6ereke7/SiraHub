package com.sirahub.controller;

import com.sirahub.model.Company;
import com.sirahub.model.Job;
import com.sirahub.model.SessionUser;
import com.sirahub.service.ApplicationService;
import com.sirahub.service.CompanyService;
import com.sirahub.service.JobService;
import com.sirahub.service.ValidationException;
import com.sirahub.service.VacancyService;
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
 * Manage Jobs for an HR Manager: the vacancies of their company, and posting,
 * editing and closing them with the same rules as the Employer (VacancyService:
 * a new or changed vacancy waits for the Admin's approval). The Employer pages
 * are shared; "jobBase" tells them where their links go.
 *
 * GET  /hr/jobs            the company's vacancies by state
 * GET  /hr/job?id=         one vacancy
 * GET  /hr/job/new         form; POST saves it
 * GET  /hr/job/edit?id=    form; POST saves it
 * POST /hr/job/close       closes it
 */
@WebServlet(name = "HRJobServlet", urlPatterns = {"/hr/jobs", "/hr/job", "/hr/job/new", "/hr/job/edit",
        "/hr/job/close"})
public class HRJobServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(HRJobServlet.class.getName());
    private static final String VIEWS = "/WEB-INF/views/employer/";
    private static final String BASE = "/hr/job";

    private static final List<String> VACANCY_FIELDS = List.of("title", "category", "type", "location", "openings",
            "deadline", "salaryMin", "salaryMax", "description", "responsibilities", "requirements",
            "experience", "education");

    private final transient CompanyService companyService = new CompanyService();
    private final transient VacancyService vacancyService = new VacancyService();
    private final transient JobService jobService = new JobService();
    private final transient ApplicationService applicationService = new ApplicationService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            Company company = company(request);
            switch (request.getServletPath()) {
                case "/hr/jobs" -> {
                    request.setAttribute("stateCounts", vacancyService.countByState(company.getCompanyId()));
                    request.setAttribute("vacancies", vacancyService.findPage(company.getCompanyId(),
                            WebSupport.number(request, "page")));
                    request.setAttribute("applicationCounts",
                            applicationService.countByVacancy(company.getCompanyId()));
                    show(request, response, "jobs.jsp");
                }
                case "/hr/job" -> {
                    Job vacancy = vacancyService.find(company.getCompanyId(), WebSupport.number(request, "id"));
                    if (vacancy == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    } else {
                        showVacancy(request, response, vacancy);
                    }
                }
                case "/hr/job/new" -> {
                    if (company.isSuspended()) {
                        response.sendRedirect(request.getContextPath() + "/hr/jobs");
                        return;
                    }
                    Map<String, String> form = new LinkedHashMap<>();
                    form.put("openings", "1");
                    showForm(request, response, form);
                }
                case "/hr/job/edit" -> {
                    Job vacancy = vacancyService.find(company.getCompanyId(), WebSupport.number(request, "id"));
                    if (vacancy == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    } else if (!vacancy.isEditable() || company.isSuspended()) {
                        response.sendRedirect(request.getContextPath() + BASE + "?id=" + vacancy.getJobId());
                    } else {
                        request.setAttribute("vacancy", vacancy);
                        request.setAttribute("rejection", vacancyService.findRejection(vacancy));
                        showForm(request, response, VacancyService.toForm(vacancy));
                    }
                }
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("The vacancies could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            Company company = company(request);
            switch (request.getServletPath()) {
                case "/hr/job/new" -> create(request, response, company);
                case "/hr/job/edit" -> update(request, response, company);
                case "/hr/job/close" -> close(request, response, company);
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("The vacancy could not be saved because of a database error.", e);
        }
    }

    private void create(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        Map<String, String> form = WebSupport.read(request, VACANCY_FIELDS);
        if (WebSupport.isRefused(request, response)) {
            showForm(request, response, form);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        try {
            int jobId = company.isSuspended() ? 0 : vacancyService.create(company.getCompanyId(), user.getUserId(), form);
            if (jobId == 0) {
                response.sendRedirect(request.getContextPath() + "/hr/jobs");
                return;
            }
            LOG.info("New vacancy by an HR Manager, job_id=" + jobId + ", user_id=" + user.getUserId());
            response.sendRedirect(request.getContextPath() + BASE + "?id=" + jobId + "&notice=created");
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            request.setAttribute("formError", "register.fix");
            showForm(request, response, form);
        }
    }

    private void update(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        Job vacancy = vacancyService.find(company.getCompanyId(), WebSupport.number(request, "id"));
        if (vacancy == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("vacancy", vacancy);
        request.setAttribute("rejection", vacancyService.findRejection(vacancy));
        Map<String, String> form = WebSupport.read(request, VACANCY_FIELDS);
        if (WebSupport.isRefused(request, response)) {
            showForm(request, response, form);
            return;
        }
        if (company.isSuspended()) {
            response.sendRedirect(request.getContextPath() + BASE + "?id=" + vacancy.getJobId());
            return;
        }
        try {
            VacancyService.UpdateResult result = vacancyService.update(company.getCompanyId(),
                    SessionUtil.currentUser(request).getUserId(), vacancy.getJobId(), form);
            if (result == VacancyService.UpdateResult.SAVED) {
                LOG.info("Vacancy changed by an HR Manager, job_id=" + vacancy.getJobId());
            }
            response.sendRedirect(request.getContextPath() + BASE + "?id=" + vacancy.getJobId() + "&notice="
                    + result.name().toLowerCase(Locale.ROOT));
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            request.setAttribute("formError", "register.fix");
            showForm(request, response, form);
        }
    }

    private void close(HttpServletRequest request, HttpServletResponse response, Company company)
            throws ServletException, IOException, SQLException {
        Job vacancy = vacancyService.find(company.getCompanyId(), WebSupport.number(request, "id"));
        if (vacancy == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (WebSupport.isRefused(request, response)) {
            showVacancy(request, response, vacancy);
            return;
        }
        boolean closed = !company.isSuspended() && vacancyService.close(company.getCompanyId(), vacancy.getJobId());
        if (closed) {
            LOG.info("Vacancy closed by an HR Manager, job_id=" + vacancy.getJobId());
        }
        response.sendRedirect(request.getContextPath() + BASE + "?id=" + vacancy.getJobId()
                + (closed ? "&notice=closed" : "&notice=locked"));
    }

    private void showVacancy(HttpServletRequest request, HttpServletResponse response, Job vacancy)
            throws ServletException, IOException, SQLException {
        request.setAttribute("vacancy", vacancy);
        request.setAttribute("rejection", vacancyService.findRejection(vacancy));
        request.setAttribute("applicationCounts", applicationService.countByVacancy(vacancy.getCompanyId()));
        show(request, response, "vacancy.jsp");
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, Map<String, String> form)
            throws ServletException, IOException, SQLException {
        request.setAttribute("form", form);
        request.setAttribute("categories", jobService.findCategories());
        request.setAttribute("employmentTypes", VacancyService.EMPLOYMENT_TYPES);
        request.setAttribute("today", LocalDate.now());
        show(request, response, "vacancy-form.jsp");
    }

    private void show(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        request.setAttribute("jobBase", BASE);
        request.setAttribute("jobsPath", "/hr/jobs");
        request.setAttribute("applicationsPath", "/hr/applications");
        WebSupport.show(request, response, VIEWS + view);
    }

    /** The HR Manager's own company. Its id never comes from the request. */
    private Company company(HttpServletRequest request) throws SQLException {
        Company company = companyService.find(SessionUtil.currentUser(request).getCompanyId());
        request.setAttribute("company", company);
        return company;
    }
}
