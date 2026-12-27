package com.sirahub.controller;

import com.sirahub.model.Application;
import com.sirahub.model.ApplicationFilter;
import com.sirahub.model.ApplicationStatus;
import com.sirahub.model.Job;
import com.sirahub.service.ApplicationService;
import com.sirahub.service.RecruitmentService;
import com.sirahub.service.VacancyService;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

/**
 * The applications for the vacancies of one company (FR-27). Employers only
 * read them: shortlisting and decisions belong to HR Managers. AccessFilter
 * lets only Employers in, and every query uses the company of their account.
 *
 * GET /employer/applications        every application, with filters (status, job, name)
 * GET /employer/application?id=     one application with the applicant's profile
 * GET /employer/application/cv?id=  the CV it was sent with
 */
@WebServlet(name = "EmployerApplicationServlet",
        urlPatterns = {"/employer/applications", "/employer/application", "/employer/application/cv"})
public class EmployerApplicationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String LIST_VIEW = "/WEB-INF/views/employer/applications.jsp";
    private static final String APPLICATION_VIEW = "/WEB-INF/views/employer/application.jsp";

    private final transient ApplicationService applicationService = new ApplicationService();
    private final transient VacancyService vacancyService = new VacancyService();
    private final transient RecruitmentService recruitmentService = new RecruitmentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Integer companyId = SessionUtil.currentUser(request).getCompanyId();
        if (companyId == null) {
            response.sendRedirect(request.getContextPath() + "/employer");
            return;
        }
        try {
            if ("/employer/applications".equals(request.getServletPath())) {
                showList(request, response, companyId);
                return;
            }
            Application application = applicationService.findForCompany(companyId, WebSupport.number(request, "id"));
            if (application == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            } else if ("/employer/application/cv".equals(request.getServletPath())) {
                WebSupport.sendCv(response, application.getCvFile(), application.getSeekerName());
            } else {
                request.setAttribute("application", application);
                request.setAttribute("applicant", applicationService.findApplicant(application));
                WebSupport.show(request, response, APPLICATION_VIEW);
            }
        } catch (SQLException e) {
            throw new ServletException("The applications could not be loaded because of a database error.", e);
        }
    }

    /**
     * Every application of the company, newest first, with the filters of the
     * HR Manager's list (status, vacancy, applicant's name). "job" alone, as
     * linked from a vacancy, shows the applications for that vacancy.
     */
    private void showList(HttpServletRequest request, HttpServletResponse response, int companyId)
            throws ServletException, IOException, SQLException {
        int jobId = WebSupport.number(request, "job");
        Job vacancy = jobId == 0 ? null : vacancyService.find(companyId, jobId);
        if (jobId != 0 && vacancy == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String name = WebSupport.query(request, "name");
        ApplicationFilter filter = new ApplicationFilter(status(request.getParameter("status")), jobId, name);
        request.setAttribute("vacancy", vacancy);
        request.setAttribute("filter", filter);
        request.setAttribute("filterQuery", "status=" + (filter.getStatus() == null ? "" : filter.getStatus())
                + "&job=" + jobId + "&name=" + URLEncoder.encode(name, StandardCharsets.UTF_8));
        request.setAttribute("statuses", ApplicationStatus.values());
        request.setAttribute("vacancyTitles", recruitmentService.findVacancies(companyId));
        request.setAttribute("applications",
                recruitmentService.findPage(companyId, filter, WebSupport.number(request, "page")));
        WebSupport.show(request, response, LIST_VIEW);
    }

    /** Reads a status name, for example "ON_HOLD". Anything else is null. */
    private static ApplicationStatus status(String name) {
        for (ApplicationStatus status : ApplicationStatus.values()) {
            if (status.name().equals(name)) {
                return status;
            }
        }
        return null;
    }
}
