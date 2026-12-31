package com.sirahub.controller;

import com.sirahub.model.Application;
import com.sirahub.model.Interview;
import com.sirahub.model.InterviewMode;
import com.sirahub.model.InterviewStatus;
import com.sirahub.model.SessionUser;
import com.sirahub.service.ApplicationService;
import com.sirahub.service.InterviewService;
import com.sirahub.service.RecruitmentService;
import com.sirahub.service.RecruitmentService.Outcome;
import com.sirahub.service.ValidationException;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Interviews in the HR Manager area (FR-33 to FR-35). AccessFilter lets only
 * HR Managers in, and every query uses the company of their account.
 *
 * GET       /hr/interviews                  all interviews, planned ones first
 * GET, POST /hr/interview/new?application=  plans an interview
 * GET, POST /hr/interview/edit?id=          moves a planned interview
 * POST      /hr/interview/cancel            cancels a planned interview
 * GET, POST /hr/interview/evaluation?id=    score and notes
 */
@WebServlet(name = "InterviewServlet", urlPatterns = {"/hr/interviews", "/hr/interview/new", "/hr/interview/edit",
        "/hr/interview/cancel", "/hr/interview/evaluation"})
public class InterviewServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(InterviewServlet.class.getName());

    private static final String LIST_VIEW = "/WEB-INF/views/hr/interviews.jsp";
    private static final String FORM_VIEW = "/WEB-INF/views/hr/interview-form.jsp";
    private static final String EVALUATION_VIEW = "/WEB-INF/views/hr/evaluation.jsp";

    private static final List<String> FIELDS = List.of("date", "time", "mode", "location", "link");
    private static final List<String> EVALUATION_FIELDS = List.of("score", "notes");

    private final transient InterviewService interviewService = new InterviewService();
    private final transient ApplicationService applicationService = new ApplicationService();
    private final transient RecruitmentService recruitmentService = new RecruitmentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int companyId = SessionUtil.currentUser(request).getCompanyId();
        String path = request.getServletPath();
        try {
            if ("/hr/interviews".equals(path)) {
                showList(request, response, companyId);
            } else if ("/hr/interview/cancel".equals(path)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
            } else if (load(request, response, companyId)) {
                Application application = (Application) request.getAttribute("application");
                Interview interview = (Interview) request.getAttribute("interview");
                Outcome outcome = check(companyId, path, application, interview);
                if (outcome != Outcome.DONE) {
                    HRServlet.redirect(request, response, application.getApplicationId(), outcome, "");
                } else if (interview == null) {
                    showForm(request, response, FORM_VIEW, Map.of());
                } else if ("/hr/interview/edit".equals(path)) {
                    showForm(request, response, FORM_VIEW, interviewService.toForm(interview));
                } else {
                    showForm(request, response, EVALUATION_VIEW, interviewService.toEvaluationForm(interview));
                }
            }
        } catch (SQLException e) {
            throw new ServletException("The interviews could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        SessionUser user = SessionUtil.currentUser(request);
        int companyId = user.getCompanyId();
        String path = request.getServletPath();
        if ("/hr/interviews".equals(path)) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        boolean evaluating = "/hr/interview/evaluation".equals(path);
        Map<String, String> form = WebSupport.read(request, evaluating ? EVALUATION_FIELDS : FIELDS);
        String view = evaluating ? EVALUATION_VIEW : FORM_VIEW;
        try {
            if (!load(request, response, companyId)) {
                return;
            }
            Application application = (Application) request.getAttribute("application");
            int id = WebSupport.number(request, "id");
            if (WebSupport.isRefused(request, response)) {
                showForm(request, response, view, "/hr/interview/cancel".equals(path)
                        ? interviewService.toForm((Interview) request.getAttribute("interview")) : form);
                return;
            }
            Outcome outcome = switch (path) {
                case "/hr/interview/new" -> interviewService.schedule(companyId, user.getUserId(),
                        application.getApplicationId(), form);
                case "/hr/interview/edit" -> interviewService.reschedule(companyId, id, form);
                case "/hr/interview/cancel" -> interviewService.cancel(companyId, id);
                default -> interviewService.evaluate(companyId, id, form);
            };
            String done = path.substring(path.lastIndexOf('/') + 1);
            if (outcome == Outcome.DONE) {
                LOG.info("Interview " + done + ", application_id=" + application.getApplicationId() + ", user_id="
                        + user.getUserId());
            }
            HRServlet.redirect(request, response, application.getApplicationId(), outcome, "interview-" + done);
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            showForm(request, response, view, form);
        } catch (SQLException e) {
            throw new ServletException("The interview could not be saved because of a database error.", e);
        }
    }

    private void showList(HttpServletRequest request, HttpServletResponse response, int companyId)
            throws ServletException, IOException, SQLException {
        InterviewStatus status = null;
        for (InterviewStatus value : InterviewStatus.values()) {
            if (value.name().equals(request.getParameter("status"))) {
                status = value;
            }
        }
        request.setAttribute("status", status);
        request.setAttribute("statuses", InterviewStatus.values());
        request.setAttribute("interviews",
                interviewService.findPageOfCompany(companyId, status, WebSupport.number(request, "page")));
        WebSupport.show(request, response, LIST_VIEW);
    }

    /**
     * Finds what the address is about: the interview "id", or for a new one
     * only the "application". Answers 404 and returns false if it is not of
     * this company.
     */
    private boolean load(HttpServletRequest request, HttpServletResponse response, int companyId)
            throws IOException, SQLException {
        Interview interview = null;
        int applicationId = WebSupport.number(request, "application");
        if (!"/hr/interview/new".equals(request.getServletPath())) {
            interview = interviewService.findForCompany(companyId, WebSupport.number(request, "id"));
            applicationId = interview == null ? 0 : interview.getApplicationId();
        }
        Application application = applicationService.findForCompany(companyId, applicationId);
        if (application == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return false;
        }
        request.setAttribute("application", application);
        request.setAttribute("interview", interview);
        return true;
    }

    /** Whether the form makes sense now. The service checks again when it is sent. */
    private Outcome check(int companyId, String path, Application application, Interview interview)
            throws SQLException {
        if (recruitmentService.findCompany(companyId).isSuspended()) {
            return Outcome.SUSPENDED;
        }
        boolean possible = switch (path) {
            case "/hr/interview/new" -> interviewService.canSchedule(application,
                    interviewService.findByApplication(companyId, application.getApplicationId()));
            case "/hr/interview/edit" -> interview.isPlanned();
            default -> interviewService.canEvaluate(application, interview);
        };
        if (!possible && interview != null && interview.isPlanned() && !interview.isStarted()) {
            return Outcome.NOT_STARTED;
        }
        return possible ? Outcome.DONE : Outcome.CHANGED;
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, String view,
            Map<String, String> form) throws ServletException, IOException {
        request.setAttribute("form", form);
        request.setAttribute("modes", InterviewMode.values());
        WebSupport.show(request, response, view);
    }
}
