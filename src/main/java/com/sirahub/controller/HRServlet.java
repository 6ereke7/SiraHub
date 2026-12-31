package com.sirahub.controller;

import com.sirahub.model.Application;
import com.sirahub.model.ApplicationFilter;
import com.sirahub.model.ApplicationStatus;
import com.sirahub.model.Interview;
import com.sirahub.service.ApplicationService;
import com.sirahub.service.InterviewService;
import com.sirahub.service.RecruitmentService;
import com.sirahub.service.RecruitmentService.Outcome;
import com.sirahub.service.WorkDashboardService;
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
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;

/**
 * The HR Manager area: dashboard and applications (FR-29 to FR-32, FR-36).
 * AccessFilter lets only HR Managers in, and every query uses the company of
 * their account. Interviews are in InterviewServlet.
 *
 * GET  /hr                     dashboard: figures, applications that wait, overview
 * GET  /hr/applications        all applications, with filters
 * GET  /hr/application?id=     one application with the applicant's profile
 * GET  /hr/application/cv?id=  the CV it was sent with
 * POST /hr/application/status  shortlists, rejects, selects or puts on hold
 */
@WebServlet(name = "HRServlet", urlPatterns = {"/hr", "/hr/applications", "/hr/application", "/hr/application/cv",
        "/hr/application/status"})
public class HRServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(HRServlet.class.getName());

    private static final String HOME_VIEW = "/WEB-INF/views/hr/home.jsp";
    private static final String LIST_VIEW = "/WEB-INF/views/hr/applications.jsp";
    private static final String APPLICATION_VIEW = "/WEB-INF/views/hr/application.jsp";

    private static final int MAX_NAME_LENGTH = 100;

    private final transient RecruitmentService recruitmentService = new RecruitmentService();
    private final transient InterviewService interviewService = new InterviewService();
    private final transient ApplicationService applicationService = new ApplicationService();
    private final transient WorkDashboardService dashboardService = new WorkDashboardService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int companyId = SessionUtil.currentUser(request).getCompanyId();
        try {
            switch (request.getServletPath()) {
                case "/hr" -> showHome(request, response, companyId);
                case "/hr/applications" -> showList(request, response, companyId);
                case "/hr/application" -> showApplication(request, response, companyId);
                case "/hr/application/cv" -> {
                    Application application = find(request, response, companyId);
                    if (application != null) {
                        WebSupport.sendCv(response, application.getCvFile(), application.getSeekerName());
                    }
                }
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("The HR area could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!"/hr/application/status".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        int companyId = SessionUtil.currentUser(request).getCompanyId();
        try {
            if (WebSupport.isRefused(request, response)) {
                showApplication(request, response, companyId);
                return;
            }
            int id = WebSupport.number(request, "id");
            ApplicationStatus to = status(request.getParameter("status"));
            Outcome outcome = recruitmentService.changeStatus(companyId, id, status(request.getParameter("seen")), to);
            if (outcome == Outcome.NOT_FOUND) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            if (outcome == Outcome.DONE) {
                LOG.info("Application set to " + to + ", application_id=" + id + ", user_id="
                        + SessionUtil.currentUser(request).getUserId());
            }
            redirect(request, response, id, outcome, "status");
        } catch (SQLException e) {
            throw new ServletException("The change could not be saved because of a database error.", e);
        }
    }

    /** Back to the application after a change. The page shows a message for "notice". */
    static void redirect(HttpServletRequest request, HttpServletResponse response, int applicationId,
            Outcome outcome, String done) throws IOException {
        String notice = outcome == Outcome.DONE ? done : outcome.name().toLowerCase(Locale.ROOT);
        response.sendRedirect(request.getContextPath() + "/hr/application?id=" + applicationId + "&notice=" + notice);
    }

    /** The dashboard: summary cards, applications that wait for a first decision and the overview ring. */
    private void showHome(HttpServletRequest request, HttpServletResponse response, int companyId)
            throws ServletException, IOException, SQLException {
        request.setAttribute("company", recruitmentService.findCompany(companyId));
        request.setAttribute("dashboard", dashboardService.hr(companyId, request.getParameter("period")));
        request.setAttribute("periods", WorkDashboardService.PERIODS);
        WebSupport.show(request, response, HOME_VIEW);
    }

    private void showList(HttpServletRequest request, HttpServletResponse response, int companyId)
            throws ServletException, IOException, SQLException {
        String name = request.getParameter("name") == null ? "" : request.getParameter("name").strip();
        name = name.substring(0, Math.min(name.length(), MAX_NAME_LENGTH));
        ApplicationFilter filter = new ApplicationFilter(status(request.getParameter("status")),
                WebSupport.number(request, "job"), name);
        request.setAttribute("filter", filter);
        request.setAttribute("filterQuery", "status=" + (filter.getStatus() == null ? "" : filter.getStatus())
                + "&job=" + filter.getJobId() + "&name=" + URLEncoder.encode(name, StandardCharsets.UTF_8));
        request.setAttribute("statuses", ApplicationStatus.values());
        request.setAttribute("vacancyTitles", recruitmentService.findVacancies(companyId));
        request.setAttribute("applications",
                recruitmentService.findPage(companyId, filter, WebSupport.number(request, "page")));
        WebSupport.show(request, response, LIST_VIEW);
    }

    private void showApplication(HttpServletRequest request, HttpServletResponse response, int companyId)
            throws ServletException, IOException, SQLException {
        Application application = find(request, response, companyId);
        if (application == null) {
            return;
        }
        List<Interview> interviews = interviewService.findByApplication(companyId, application.getApplicationId());
        boolean suspended = recruitmentService.findCompany(companyId).isSuspended();
        request.setAttribute("application", application);
        request.setAttribute("applicant", applicationService.findApplicant(application));
        request.setAttribute("interviews", interviews);
        request.setAttribute("suspended", suspended);
        if (!suspended) {
            request.setAttribute("nextStatuses", recruitmentService.nextStatuses(application, interviews));
            request.setAttribute("canSchedule", interviewService.canSchedule(application, interviews));
            request.setAttribute("canEvaluate", interviews.stream()
                    .filter(interview -> interviewService.canEvaluate(application, interview))
                    .map(Interview::getInterviewId).toList());
        }
        WebSupport.show(request, response, APPLICATION_VIEW);
    }

    /** Finds an application of this company, or answers 404 and returns null. */
    private Application find(HttpServletRequest request, HttpServletResponse response, int companyId)
            throws IOException, SQLException {
        Application application = applicationService.findForCompany(companyId, WebSupport.number(request, "id"));
        if (application == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
        return application;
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
