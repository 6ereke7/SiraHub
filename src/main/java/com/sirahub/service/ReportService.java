package com.sirahub.service;

import com.sirahub.dao.ReportDAO;
import com.sirahub.dao.ReportDAO.Scope;
import com.sirahub.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reports on vacancies, applications, interviews and hiring decisions,
 * filterable by date range (FR-48). Admins see all companies; Employers and
 * HR Managers only their own company. Also the Admin dashboard figures (FR-37).
 */
public class ReportService {

    private final ReportDAO dao = new ReportDAO();

    /** A date range from the request, or the reason it cannot be used. */
    public record Range(LocalDate from, LocalDate to, String error) {
    }

    /**
     * Reads "from" and "to" (yyyy-mm-dd, both optional). A day that is not a
     * date, or a "from" after "to", gives an error and no range.
     */
    public static Range range(String from, String to) {
        try {
            LocalDate start = day(from);
            LocalDate end = day(to);
            if (start != null && end != null && start.isAfter(end)) {
                return new Range(null, null, "error.report.order");
            }
            return new Range(start, end, null);
        } catch (DateTimeParseException e) {
            return new Range(null, null, "error.report.date");
        }
    }

    private static LocalDate day(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        LocalDate day = LocalDate.parse(text.strip());
        if (day.getYear() < 2000 || day.getYear() > 2100) {
            throw new DateTimeParseException("Out of range", text, 0);
        }
        return day;
    }

    /** The report of one company (companyId above 0) or of all (0). */
    public Map<String, Object> report(int companyId, LocalDate from, LocalDate to) throws SQLException {
        Scope scope = new Scope(companyId, from, to);
        Map<String, Object> report = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection()) {
            report.put("vacancyStates", dao.vacancyStates(con, scope));
            report.put("byStatus", dao.applications(con, scope));
            report.put("interviews", dao.interviews(con, scope));
            if (companyId > 0) {
                report.put("vacancies", dao.vacancies(con, scope));
            } else {
                report.put("companies", dao.companies(con, scope));
            }
        }
        return report;
    }

    /** The figures of the Admin dashboard: companies, vacancies, applications and interviews of all time. */
    public Map<String, Object> dashboard() throws SQLException {
        Scope scope = Scope.all();
        Map<String, Object> figures = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection()) {
            figures.put("companyStates", dao.companyStates(con));
            figures.put("vacancyStates", dao.vacancyStates(con, scope));
            figures.put("byStatus", dao.applications(con, scope));
            figures.put("interviews", dao.interviews(con, scope));
        }
        return figures;
    }
}
