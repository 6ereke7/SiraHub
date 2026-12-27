package com.sirahub.controller;

import com.sirahub.dao.AuditDAO;
import com.sirahub.model.Job;
import com.sirahub.service.AdminToolsService;
import com.sirahub.service.AdminToolsService.VacancyResult;
import com.sirahub.service.ApprovalService;
import com.sirahub.service.ValidationException;
import com.sirahub.util.CsrfUtil;
import com.sirahub.util.LanguageUtil;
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
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The Admin's vacancy work (FR-42). AccessFilter lets only Admins in and
 * reads the account from the database on every request.
 *
 * GET  /admin/vacancies             vacancies that wait for approval
 * GET  /admin/vacancy?id=           one vacancy with its company, Employer and history
 * POST /admin/vacancy/approve       makes it public
 * POST /admin/vacancy/reject        rejects it with a reason
 * GET  /admin/vacancies/open        approved vacancies: q, company, category, status, page
 * POST /admin/vacancy/close         closes an open vacancy and tells its Employer
 * POST /admin/vacancy/reopen        opens a closed vacancy again (before its deadline)
 * GET  /admin/vacancy/delete?id=    asks for confirmation
 * POST /admin/vacancy/delete        deletes a vacancy without applications; its history stays
 * GET  /admin/vacancies/history     every approval and rejection: q, decision, page
 * GET  /admin/activity              every recorded Admin action: type, page
 */
@WebServlet(name = "AdminVacancyServlet",
        urlPatterns = {"/admin/vacancies", "/admin/vacancy", "/admin/vacancy/approve", "/admin/vacancy/reject",
                "/admin/vacancies/open", "/admin/vacancy/close", "/admin/vacancy/reopen", "/admin/vacancy/delete",
                "/admin/vacancies/history", "/admin/activity"})
public class AdminVacancyServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String LIST_VIEW = "/WEB-INF/views/admin/vacancies.jsp";
    private static final String VACANCY_VIEW = "/WEB-INF/views/admin/vacancy.jsp";
    private static final String OPEN_VIEW = "/WEB-INF/views/admin/open-vacancies.jsp";
    private static final String DELETE_VIEW = "/WEB-INF/views/admin/vacancy-delete.jsp";
    private static final String HISTORY_VIEW = "/WEB-INF/views/admin/history.jsp";
    private static final String ACTIVITY_VIEW = "/WEB-INF/views/admin/activity.jsp";

    private static final Set<String> STATES = Set.of("OPEN", "EXPIRED", "CLOSED");

    private final transient ApprovalService approvalService = new ApprovalService();
    private final transient AdminToolsService adminTools = new AdminToolsService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            switch (request.getServletPath()) {
                case "/admin/vacancies" -> {
                    request.setAttribute("vacancies", approvalService.findPending(number(request, "page")));
                    show(request, response, LIST_VIEW);
                }
                case "/admin/vacancy" -> showVacancy(request, response);
                case "/admin/vacancies/open" -> showApproved(request, response);
                case "/admin/vacancy/delete" -> showDelete(request, response);
                case "/admin/vacancies/history" -> showHistory(request, response);
                case "/admin/activity" -> showActivity(request, response);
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
            switch (request.getServletPath()) {
                case "/admin/vacancy/approve" -> decide(request, response, false);
                case "/admin/vacancy/reject" -> decide(request, response, true);
                case "/admin/vacancy/close" -> change(request, response, "closed");
                case "/admin/vacancy/reopen" -> change(request, response, "reopened");
                case "/admin/vacancy/delete" -> delete(request, response);
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("The vacancy could not be changed because of a database error.", e);
        }
    }

    /** Saves the decision. If that is not possible, shows the vacancy again with the typed reason. */
    private void decide(HttpServletRequest request, HttpServletResponse response, boolean reject)
            throws ServletException, IOException, SQLException {
        String reason = request.getParameter("reason");
        Map<String, String> form = Map.of("reason", reason == null ? "" : reason);
        request.setAttribute("form", form);

        if (!CsrfUtil.isValid(request)) {
            showProblem(request, response, HttpServletResponse.SC_FORBIDDEN, "error.form.expired");
            return;
        }
        int adminId = SessionUtil.currentUser(request).getUserId();
        int jobId = number(request, "id");
        String version = request.getParameter("version");
        try {
            ApprovalService.Result result = reject
                    ? approvalService.reject(adminId, jobId, version, form)
                    : approvalService.approve(adminId, jobId, version);
            if (result == ApprovalService.Result.DONE) {
                response.sendRedirect(request.getContextPath() + "/admin/vacancy?id=" + jobId + "&notice=done");
            } else {
                showProblem(request, response, HttpServletResponse.SC_CONFLICT,
                        "approval.error." + result.name().toLowerCase(Locale.ROOT));
            }
        } catch (ValidationException e) {
            request.setAttribute("errors", e.getFieldErrors());
            showProblem(request, response, HttpServletResponse.SC_BAD_REQUEST, "approval.error.reason");
        }
    }

    /** Closes or reopens an approved vacancy. */
    private void change(HttpServletRequest request, HttpServletResponse response, String done)
            throws ServletException, IOException, SQLException {
        if (!CsrfUtil.isValid(request)) {
            showProblem(request, response, HttpServletResponse.SC_FORBIDDEN, "error.form.expired");
            return;
        }
        int adminId = SessionUtil.currentUser(request).getUserId();
        int jobId = number(request, "id");
        VacancyResult result = "closed".equals(done)
                ? adminTools.closeVacancy(adminId, jobId) : adminTools.reopenVacancy(adminId, jobId);
        if (result == VacancyResult.DONE) {
            response.sendRedirect(request.getContextPath() + "/admin/vacancy?id=" + jobId + "&notice=" + done);
        } else if (result == VacancyResult.MISSING) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        } else {
            showProblem(request, response, HttpServletResponse.SC_CONFLICT,
                    "admin.vacancy.error." + result.name().toLowerCase(Locale.ROOT));
        }
    }

    /** The confirmation page: what deleting means, and whether it is possible. */
    private void showDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        Job vacancy = approvalService.find(number(request, "id"));
        if (vacancy == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("vacancy", vacancy);
        request.setAttribute("company", approvalService.findCompany(vacancy));
        request.setAttribute("applicationCount", adminTools.countApplications(vacancy.getJobId()));
        show(request, response, DELETE_VIEW);
    }

    private void delete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        int jobId = number(request, "id");
        String reason = request.getParameter("reason");
        request.setAttribute("form", Map.of("reason", reason == null ? "" : reason));
        if (!CsrfUtil.isValid(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            request.setAttribute("formError", "error.form.expired");
            showDelete(request, response);
            return;
        }
        String checked;
        try {
            checked = AdminToolsService.deleteReason(Map.of("reason", reason == null ? "" : reason));
        } catch (ValidationException e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("errors", e.getFieldErrors());
            showDelete(request, response);
            return;
        }
        VacancyResult result = adminTools.deleteVacancy(SessionUtil.currentUser(request).getUserId(), jobId, checked);
        switch (result) {
            case DONE -> response.sendRedirect(request.getContextPath()
                    + "/admin/vacancies/open?notice=deleted");
            case MISSING -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            default -> {
                response.setStatus(HttpServletResponse.SC_CONFLICT);
                request.setAttribute("formError", "admin.vacancy.error.has_applications");
                showDelete(request, response);
            }
        }
    }

    private void showApproved(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        String query = AdminTools.text(request, "q");
        int company = number(request, "company");
        int category = number(request, "category");
        String state = request.getParameter("status");
        if (state == null || !STATES.contains(state)) {
            state = null;
        }
        request.setAttribute("vacancies",
                adminTools.approvedVacancies(query, company, category, state, number(request, "page")));
        request.setAttribute("q", query);
        request.setAttribute("companyFilter", company);
        request.setAttribute("categoryFilter", category);
        request.setAttribute("statusFilter", state == null ? "" : state);
        request.setAttribute("companies", adminTools.companyNames());
        request.setAttribute("categories", adminTools.categories());
        StringBuilder filters = new StringBuilder();
        if (!query.isEmpty()) {
            filters.append("&q=").append(URLEncoder.encode(query, StandardCharsets.UTF_8));
        }
        if (company > 0) {
            filters.append("&company=").append(company);
        }
        if (category > 0) {
            filters.append("&category=").append(category);
        }
        if (state != null) {
            filters.append("&status=").append(state);
        }
        request.setAttribute("filterQuery", filters.length() == 0 ? "" : filters.substring(1));
        show(request, response, OPEN_VIEW);
    }

    private void showHistory(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        String query = AdminTools.text(request, "q");
        String decision = request.getParameter("decision");
        Boolean approved = "APPROVED".equals(decision) ? Boolean.TRUE : "REJECTED".equals(decision) ? Boolean.FALSE : null;
        request.setAttribute("reviews", adminTools.reviews(query, approved, number(request, "page")));
        request.setAttribute("q", query);
        request.setAttribute("decisionFilter", approved == null ? "" : approved ? "APPROVED" : "REJECTED");
        show(request, response, HISTORY_VIEW);
    }

    private void showActivity(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        AuditDAO.Target target = null;
        for (AuditDAO.Target t : AuditDAO.Target.values()) {
            if (t.name().equals(request.getParameter("type"))) {
                target = t;
            }
        }
        // One record (type and id), as the "all actions" link of an account, company or vacancy page asks.
        int targetId = target == null ? 0 : number(request, "id");
        request.setAttribute("actions", adminTools.actions(target, targetId, number(request, "page")));
        request.setAttribute("typeFilter", target == null ? "" : target.name());
        request.setAttribute("idFilter", targetId);
        request.setAttribute("types", AuditDAO.Target.values());
        show(request, response, ACTIVITY_VIEW);
    }

    private void showProblem(HttpServletRequest request, HttpServletResponse response, int status, String message)
            throws ServletException, IOException, SQLException {
        response.setStatus(status);
        request.setAttribute("formError", message);
        showVacancy(request, response);
    }

    private void showVacancy(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        Job vacancy = approvalService.find(number(request, "id"));
        if (vacancy == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("vacancy", vacancy);
        request.setAttribute("version", ApprovalService.version(vacancy));
        request.setAttribute("company", approvalService.findCompany(vacancy));
        request.setAttribute("employer", approvalService.findEmployer(vacancy));
        request.setAttribute("rejection", approvalService.findLastRejection(vacancy));
        request.setAttribute("reviews", adminTools.reviewsOfVacancy(vacancy.getJobId()));
        request.setAttribute("actions",
                adminTools.actions(AuditDAO.Target.VACANCY, vacancy.getJobId(), number(request, "page")));
        request.setAttribute("applicationCount", adminTools.countApplications(vacancy.getJobId()));
        show(request, response, VACANCY_VIEW);
    }

    private static void show(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        LanguageUtil.choose(request, response);
        request.getRequestDispatcher(view).forward(request, response);
    }

    /** Reads a whole number above 0. Anything else is 0, which no record has. */
    private static int number(HttpServletRequest request, String name) {
        return AdminTools.number(request, name);
    }
}
