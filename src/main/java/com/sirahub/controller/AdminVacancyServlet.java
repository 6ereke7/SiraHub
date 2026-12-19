package com.sirahub.controller;

import com.sirahub.model.Job;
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
import java.sql.SQLException;
import java.util.Locale;
import java.util.Map;

/**
 * Approves and rejects vacancies (FR-42). AccessFilter lets only Admins in and
 * reads the account from the database on every request.
 *
 * GET  /admin/vacancies        vacancies that wait for approval
 * GET  /admin/vacancy?id=      one vacancy with its company and Employer
 * POST /admin/vacancy/approve  makes it public
 * POST /admin/vacancy/reject   rejects it with a reason
 */
@WebServlet(name = "AdminVacancyServlet",
        urlPatterns = {"/admin/vacancies", "/admin/vacancy", "/admin/vacancy/approve", "/admin/vacancy/reject"})
public class AdminVacancyServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String LIST_VIEW = "/WEB-INF/views/admin/vacancies.jsp";
    private static final String VACANCY_VIEW = "/WEB-INF/views/admin/vacancy.jsp";

    private final transient ApprovalService approvalService = new ApprovalService();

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
                default -> response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }
        } catch (SQLException e) {
            throw new ServletException("The decision could not be saved because of a database error.", e);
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
        show(request, response, VACANCY_VIEW);
    }

    private static void show(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        LanguageUtil.choose(request, response);
        request.getRequestDispatcher(view).forward(request, response);
    }

    /** Reads a whole number above 0. Anything else is 0, which no record has. */
    private static int number(HttpServletRequest request, String name) {
        try {
            return Math.max(0, Integer.parseInt(request.getParameter(name)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
