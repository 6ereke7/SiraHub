package com.sirahub.controller;

import com.sirahub.model.Application;
import com.sirahub.model.Job;
import com.sirahub.service.ApplicationService;
import com.sirahub.service.VacancyService;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;

/**
 * The applications for the vacancies of one company (FR-27). Employers only
 * read them: shortlisting and decisions belong to HR Managers. AccessFilter
 * lets only Employers in, and every query uses the company of their account.
 *
 * GET /employer/applications?job=   the applications for one vacancy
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

    private void showList(HttpServletRequest request, HttpServletResponse response, int companyId)
            throws ServletException, IOException, SQLException {
        Job vacancy = vacancyService.find(companyId, WebSupport.number(request, "job"));
        if (vacancy == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("vacancy", vacancy);
        request.setAttribute("applications", applicationService.findPageOfVacancy(companyId, vacancy.getJobId(),
                WebSupport.number(request, "page")));
        WebSupport.show(request, response, LIST_VIEW);
    }
}
