package com.sirahub.controller;

import com.sirahub.model.Company;
import com.sirahub.model.SessionUser;
import com.sirahub.model.WorkLists.VacancyReport;
import com.sirahub.service.RecruitmentService;
import com.sirahub.service.ValidationException;
import com.sirahub.service.WorkDashboardService;
import com.sirahub.util.SessionUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Logger;

/**
 * The HR Manager's search, companies, job seekers, reports and announcements.
 * AccessFilter lets only HR Managers in; every list is of their own company,
 * except the companies, which are the active companies of SiraHub.
 *
 * GET  /hr/search?q=           vacancies and applications of the company
 * GET  /hr/companies?q=&page=  active companies with their open vacancies
 * GET  /hr/seekers?q=&page=    Job Seekers who applied to the company
 * GET  /hr/reports             applications by vacancy, month and status; interviews
 * GET  /hr/reports/csv         the vacancy report as a CSV file
 * GET  /hr/announcements       the form and the announcements sent
 * POST /hr/announcements       sends one to the applicants (of one vacancy, or of all)
 */
@WebServlet(name = "HRToolsServlet", urlPatterns = {"/hr/search", "/hr/companies", "/hr/seekers", "/hr/reports",
        "/hr/reports/csv", "/hr/announcements"})
public class HRToolsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(HRToolsServlet.class.getName());
    private static final String VIEWS = "/WEB-INF/views/hr/";

    private final transient WorkDashboardService service = new WorkDashboardService();
    private final transient RecruitmentService recruitmentService = new RecruitmentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int companyId = SessionUtil.currentUser(request).getCompanyId();
        try {
            switch (request.getServletPath()) {
                case "/hr/search" -> {
                    String query = WebSupport.query(request, "q");
                    request.setAttribute("query", query);
                    if (!query.isEmpty()) {
                        request.setAttribute("found", service.search(companyId, query));
                    }
                    WebSupport.show(request, response, VIEWS + "search.jsp");
                }
                case "/hr/companies" -> {
                    String query = WebSupport.query(request, "q");
                    int page = Math.max(1, WebSupport.number(request, "page"));
                    request.setAttribute("query", query);
                    request.setAttribute("page", page);
                    request.setAttribute("total", service.countCompanies(query));
                    request.setAttribute("companies", service.companies(companyId, query, page));
                    request.setAttribute("pageSize", WorkDashboardService.PAGE_SIZE);
                    WebSupport.show(request, response, VIEWS + "companies.jsp");
                }
                case "/hr/seekers" -> {
                    String query = WebSupport.query(request, "q");
                    int page = Math.max(1, WebSupport.number(request, "page"));
                    request.setAttribute("query", query);
                    request.setAttribute("page", page);
                    request.setAttribute("total", service.countSeekers(companyId, query));
                    request.setAttribute("seekers", service.seekers(companyId, query, page));
                    request.setAttribute("pageSize", WorkDashboardService.PAGE_SIZE);
                    WebSupport.show(request, response, VIEWS + "seekers.jsp");
                }
                case "/hr/reports" -> {
                    request.setAttribute("report", service.vacancyReport(companyId));
                    request.setAttribute("months", service.months(companyId));
                    request.setAttribute("byStatus", service.countByStatus(companyId));
                    request.setAttribute("interviews", service.interviews(companyId));
                    WebSupport.show(request, response, VIEWS + "reports.jsp");
                }
                case "/hr/reports/csv" -> sendCsv(request, response, service.vacancyReport(companyId));
                case "/hr/announcements" -> showAnnouncements(request, response, companyId);
                default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (SQLException e) {
            throw new ServletException("The HR page could not be loaded because of a database error.", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!"/hr/announcements".equals(request.getServletPath())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        SessionUser user = SessionUtil.currentUser(request);
        int companyId = user.getCompanyId();
        try {
            if (WebSupport.isRefused(request, response)) {
                keepForm(request);
                showAnnouncements(request, response, companyId);
                return;
            }
            Company company = recruitmentService.findCompany(companyId);
            if (company.isSuspended()) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                request.setAttribute("formError", "hr.suspended");
                keepForm(request);
                showAnnouncements(request, response, companyId);
                return;
            }
            int jobId = WebSupport.number(request, "job");
            if (jobId != 0 && !recruitmentService.findVacancies(companyId).containsKey(jobId)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            int reached = service.announce(companyId, user.getUserId(), jobId, request.getParameter("subject"),
                    request.getParameter("text"));
            LOG.info("Announcement sent to " + reached + " Job Seekers, user_id=" + user.getUserId());
            response.sendRedirect(request.getContextPath() + "/hr/announcements?notice="
                    + (reached == 0 ? "nobody" : "sent&count=" + reached));
        } catch (ValidationException e) {
            WebSupport.refuse(request, response, e);
            keepForm(request);
            try {
                showAnnouncements(request, response, companyId);
            } catch (SQLException ex) {
                throw new ServletException("The announcements could not be loaded because of a database error.", ex);
            }
        } catch (SQLException e) {
            throw new ServletException("The announcement could not be sent because of a database error.", e);
        }
    }

    private void showAnnouncements(HttpServletRequest request, HttpServletResponse response, int companyId)
            throws ServletException, IOException, SQLException {
        request.setAttribute("company", recruitmentService.findCompany(companyId));
        request.setAttribute("vacancyTitles", recruitmentService.findVacancies(companyId));
        request.setAttribute("everyone", service.countRecipients(companyId, 0));
        request.setAttribute("announcements", service.announcements(companyId));
        request.setAttribute("maxSubject", WorkDashboardService.MAX_SUBJECT);
        request.setAttribute("maxText", WorkDashboardService.MAX_TEXT);
        WebSupport.show(request, response, VIEWS + "announcements.jsp");
    }

    private static void keepForm(HttpServletRequest request) {
        request.setAttribute("formSubject", request.getParameter("subject"));
        request.setAttribute("formText", request.getParameter("text"));
        request.setAttribute("formJob", WebSupport.number(request, "job"));
    }

    /** The vacancy report as a CSV file that spreadsheet programs open (UTF-8 with a byte order mark). */
    private static void sendCsv(HttpServletRequest request, HttpServletResponse response, List<VacancyReport> report)
            throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"sirahub-vacancy-report-" + LocalDate.now() + ".csv\"");
        response.setHeader("X-Content-Type-Options", "nosniff");
        PrintWriter out = response.getWriter();
        out.write('\ufeff');
        String[] head = {"report.vacancy", "report.state", "report.total", "application.status.SUBMITTED",
            "application.status.SHORTLISTED", "application.status.INTERVIEW_SCHEDULED",
            "application.status.SELECTED", "application.status.REJECTED", "application.status.ON_HOLD",
            "application.status.WITHDRAWN"};
        StringBuilder line = new StringBuilder();
        for (String key : head) {
            line.append(line.length() == 0 ? "" : ",").append(cell(WebSupport.text(request, key)));
        }
        out.write(line + "\r\n");
        for (VacancyReport row : report) {
            out.write(cell(row.title()) + "," + cell(WebSupport.text(request, "state." + row.state())) + ","
                    + row.total() + "," + row.submitted() + "," + row.shortlisted() + "," + row.interview() + ","
                    + row.selected() + "," + row.rejected() + "," + row.onHold() + "," + row.withdrawn() + "\r\n");
        }
        out.flush();
    }

    /** A quoted CSV cell. Text that a spreadsheet would read as a formula starts with an apostrophe. */
    private static String cell(String text) {
        String value = text == null ? "" : text;
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) {
            value = "'" + value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
