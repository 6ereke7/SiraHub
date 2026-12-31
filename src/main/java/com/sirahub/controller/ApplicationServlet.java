package com.sirahub.controller;

import com.sirahub.model.Application;
import com.sirahub.model.Job;
import com.sirahub.service.ApplicationService;
import com.sirahub.service.SeekerService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Sends an application (FR-14 to FR-16), shows one to the Job Seeker who sent
 * it (FR-17) and withdraws it (FR-18). AccessFilter lets only Job Seekers in.
 *
 * GET, POST /seeker/apply?job=            the vacancy and the form to apply
 * GET       /seeker/application?id=       one application
 * GET       /seeker/application/cv?id=    the CV it was sent with
 * POST      /seeker/application/withdraw  withdraws it
 */
@WebServlet(name = "ApplicationServlet", urlPatterns = {"/seeker/apply", "/seeker/application",
        "/seeker/application/cv", "/seeker/application/withdraw"})
@MultipartConfig(maxRequestSize = WebSupport.MAX_FORM_BYTES)
public class ApplicationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(ApplicationServlet.class.getName());

    private static final String APPLY_VIEW = "/WEB-INF/views/seeker/apply.jsp";
    private static final String APPLICATION_VIEW = "/WEB-INF/views/seeker/application.jsp";

    private static final List<String> FIELDS = List.of("coverLetter");

    private final transient ApplicationService applicationService = new ApplicationService();
    private final transient SeekerService seekerService = new SeekerService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int userId = SessionUtil.currentUser(request).getUserId();
        try {
            switch (request.getServletPath()) {
                case "/seeker/apply" -> {
                    if (!isAnswered(request, response, userId)) {
                        showForm(request, response, userId, Map.of());
                    }
                }
                case "/seeker/application" -> showApplication(request, response, userId);
                case "/seeker/application/cv" -> {
                    Application application = find(request, response, userId);
                    if (application != null) {
                        WebSupport.sendCv(response, application.getCvFile(), application.getSeekerName());
                    }
                }
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("The application could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int userId = SessionUtil.currentUser(request).getUserId();
        try {
            switch (request.getServletPath()) {
                case "/seeker/apply" -> apply(request, response, userId);
                case "/seeker/application/withdraw" -> withdraw(request, response, userId);
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("The application could not be saved because of a database error.", e);
        }
    }

    private void apply(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException, SQLException {
        boolean refused = WebSupport.isRefused(request, response);
        Map<String, String> form = WebSupport.read(request, FIELDS);
        if (isAnswered(request, response, userId)) {
            return;
        }
        if (refused) {
            showForm(request, response, userId, form);
            return;
        }
        int jobId = WebSupport.number(request, "job");
        Part file = WebSupport.uploadedCv(request);
        try (InputStream data = file == null ? null : file.getInputStream()) {
            int id = applicationService.apply(userId, jobId, form,
                    file == null ? null : file.getSubmittedFileName(), data);
            if (id != 0) {
                LOG.info("New application, application_id=" + id + ", job_id=" + jobId + ", user_id=" + userId);
                redirect(request, response, id, "sent");
            } else if (!isAnswered(request, response, userId)) {
                // The vacancy was closed and opened again in the same moment.
                showForm(request, response, userId, form);
            }
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            showForm(request, response, userId, form);
        }
    }

    /**
     * Answers the request if this seeker cannot apply for the vacancy: shows
     * the application that they already sent, or says that the vacancy is not
     * open. A vacancy that is not public looks like one that does not exist.
     */
    private boolean isAnswered(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException, SQLException {
        int jobId = WebSupport.number(request, "job");
        int existing = applicationService.findId(userId, jobId);
        if (existing != 0) {
            redirect(request, response, existing, "exists");
            return true;
        }
        Job vacancy = applicationService.findOpenVacancy(jobId);
        request.setAttribute("vacancy", vacancy);
        if (vacancy == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            WebSupport.show(request, response, APPLY_VIEW);
            return true;
        }
        return false;
    }

    private void showForm(HttpServletRequest request, HttpServletResponse response, int userId,
            Map<String, String> form) throws ServletException, IOException, SQLException {
        request.setAttribute("form", form);
        request.setAttribute("profile", seekerService.find(userId));
        WebSupport.show(request, response, APPLY_VIEW);
    }

    private void withdraw(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException, SQLException {
        if (WebSupport.isRefused(request, response)) {
            showApplication(request, response, userId);
            return;
        }
        Application application = find(request, response, userId);
        if (application != null) {
            boolean withdrawn = applicationService.withdraw(userId, application.getApplicationId());
            if (withdrawn) {
                LOG.info("Application withdrawn, application_id=" + application.getApplicationId());
            }
            redirect(request, response, application.getApplicationId(), withdrawn ? "withdrawn" : "locked");
        }
    }

    private void showApplication(HttpServletRequest request, HttpServletResponse response, int userId)
            throws ServletException, IOException, SQLException {
        Application application = find(request, response, userId);
        if (application != null) {
            request.setAttribute("application", application);
            WebSupport.show(request, response, APPLICATION_VIEW);
        }
    }

    /** Finds an application of this seeker, or answers 404 and returns null. */
    private Application find(HttpServletRequest request, HttpServletResponse response, int userId)
            throws IOException, SQLException {
        Application application = applicationService.findOwn(userId, WebSupport.number(request, "id"));
        if (application == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
        return application;
    }

    private static void redirect(HttpServletRequest request, HttpServletResponse response, int id, String notice)
            throws IOException {
        response.sendRedirect(request.getContextPath() + "/seeker/application?id=" + id + "&notice=" + notice);
    }
}
