package com.sirahub.controller;

import com.sirahub.dao.ReportDAO.CompanyReport;
import com.sirahub.model.SessionUser;
import com.sirahub.model.WorkLists.VacancyReport;
import com.sirahub.service.ReportService;
import com.sirahub.service.WorkDashboardService;
import com.sirahub.util.LanguageUtil;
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
import java.util.Map;

/**
 * Reports on vacancies, applications, interviews and hiring decisions,
 * filterable by date range (FR-48). AccessFilter lets each role into its own
 * area only: the Admin sees every company, an Employer or HR Manager only the
 * company of their account, which is taken from the session, never from the request.
 *
 * GET /admin/reports?from=&to=       all companies       /admin/reports/csv    the company table
 * GET /employer/reports?from=&to=    the own company     /employer/reports/csv the vacancy table
 * GET /hr/reports?from=&to=          the own company     /hr/reports/csv       the vacancy table
 */
@WebServlet(name = "ReportServlet", urlPatterns = {"/admin/reports", "/admin/reports/csv", "/employer/reports",
        "/employer/reports/csv", "/hr/reports", "/hr/reports/csv"})
public class ReportServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final transient ReportService reportService = new ReportService();
    private final transient WorkDashboardService dashboardService = new WorkDashboardService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        boolean csv = path.endsWith("/csv");
        String base = csv ? path.substring(0, path.length() - "/csv".length()) : path;
        SessionUser user = SessionUtil.currentUser(request);
        boolean admin = "/admin/reports".equals(base);
        int companyId = admin ? 0 : user.getCompanyId();
        if (!admin && companyId <= 0) {
            // An Employer without a company sets it up first.
            response.sendRedirect(request.getContextPath() + "/employer/company/edit");
            return;
        }
        ReportService.Range range = ReportService.range(request.getParameter("from"), request.getParameter("to"));
        try {
            Map<String, Object> report = reportService.report(companyId, range.from(), range.to());
            if (csv) {
                if (admin) {
                    sendCompanies(request, response, cast(report.get("companies")), range);
                } else {
                    sendVacancies(request, response, cast(report.get("vacancies")), range);
                }
                return;
            }
            report.forEach(request::setAttribute);
            request.setAttribute("from", range.error() == null && range.from() != null ? range.from().toString() : "");
            request.setAttribute("to", range.error() == null && range.to() != null ? range.to().toString() : "");
            if (range.error() != null) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                request.setAttribute("rangeError", range.error());
                request.setAttribute("from", clean(request.getParameter("from")));
                request.setAttribute("to", clean(request.getParameter("to")));
            }
            request.setAttribute("ranged", range.from() != null || range.to() != null);
            request.setAttribute("reportBase", base);
            request.setAttribute("csvQuery", query(range));
            if (admin) {
                LanguageUtil.choose(request, response);
                request.getRequestDispatcher("/WEB-INF/views/admin/reports.jsp").forward(request, response);
                return;
            }
            request.setAttribute("months", dashboardService.months(companyId));
            request.setAttribute("jobBase", user.isHrManager() ? "/hr/job" : "/employer/vacancy");
            request.setAttribute("applicationsPath", user.isHrManager() ? "/hr/applications" : "/employer/applications");
            WebSupport.show(request, response, "/WEB-INF/views/hr/reports.jsp");
        } catch (SQLException e) {
            throw new ServletException("The report could not be loaded because of a database error.", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> List<T> cast(Object list) {
        return (List<T>) list;
    }

    /** What the user typed, for the form again: digits and dashes only, at most 10. */
    private static String clean(String text) {
        if (text == null) {
            return "";
        }
        String value = text.replaceAll("[^0-9-]", "");
        return value.length() > 10 ? value.substring(0, 10) : value;
    }

    /** "?from=..&to=.." for the CSV link, so the file has the same range as the page. */
    private static String query(ReportService.Range range) {
        StringBuilder q = new StringBuilder();
        if (range.from() != null) {
            q.append("from=").append(range.from());
        }
        if (range.to() != null) {
            q.append(q.length() == 0 ? "" : "&").append("to=").append(range.to());
        }
        return q.length() == 0 ? "" : "?" + q;
    }

    private static PrintWriter startCsv(HttpServletResponse response, String name, ReportService.Range range)
            throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        String dates = (range.from() == null ? "" : "-from-" + range.from()) + (range.to() == null ? "" : "-to-" + range.to());
        response.setHeader("Content-Disposition",
                "attachment; filename=\"sirahub-" + name + "-report" + dates + "-" + LocalDate.now() + ".csv\"");
        response.setHeader("X-Content-Type-Options", "nosniff");
        PrintWriter out = response.getWriter();
        out.write('\ufeff');
        return out;
    }

    private static void head(HttpServletRequest request, PrintWriter out, String... keys) {
        StringBuilder line = new StringBuilder();
        for (String key : keys) {
            line.append(line.length() == 0 ? "" : ",").append(cell(WebSupport.text(request, key)));
        }
        out.write(line + "\r\n");
    }

    /** The vacancy table as a CSV file that spreadsheet programs open (UTF-8 with a byte order mark). */
    private static void sendVacancies(HttpServletRequest request, HttpServletResponse response,
            List<VacancyReport> report, ReportService.Range range) throws IOException {
        PrintWriter out = startCsv(response, "vacancy", range);
        head(request, out, "report.vacancy", "report.state", "report.total", "application.status.SUBMITTED",
                "application.status.SHORTLISTED", "application.status.INTERVIEW_SCHEDULED",
                "application.status.SELECTED", "application.status.REJECTED", "application.status.ON_HOLD",
                "application.status.WITHDRAWN");
        for (VacancyReport row : report) {
            out.write(cell(row.title()) + "," + cell(WebSupport.text(request, "state." + row.state())) + ","
                    + row.total() + "," + row.submitted() + "," + row.shortlisted() + "," + row.interview() + ","
                    + row.selected() + "," + row.rejected() + "," + row.onHold() + "," + row.withdrawn() + "\r\n");
        }
        out.flush();
    }

    /** The Admin's company table as a CSV file. */
    private static void sendCompanies(HttpServletRequest request, HttpServletResponse response,
            List<CompanyReport> report, ReportService.Range range) throws IOException {
        PrintWriter out = startCsv(response, "company", range);
        head(request, out, "report.company", "report.companyState", "report.vacancies", "report.applications",
                "work.nav.interviews", "application.status.SELECTED");
        for (CompanyReport row : report) {
            out.write(cell(row.name()) + "," + cell(WebSupport.text(request,
                    row.suspended() ? "admin.company.SUSPENDED" : "admin.company.ACTIVE")) + ","
                    + row.vacancies() + "," + row.applications() + "," + row.interviews() + "," + row.selected()
                    + "\r\n");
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
