package com.sirahub.dao;

import com.sirahub.model.ApplicationStatus;
import com.sirahub.model.WorkLists.InterviewSummary;
import com.sirahub.model.WorkLists.VacancyReport;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reports on vacancies, applications, interviews and hiring decisions (FR-48)
 * and the Admin dashboard figures (FR-37). Every query takes a Scope: one
 * company (Employer, HR Manager) or all of them (Admin), and an optional date
 * range. Vacancies count by the day they were posted, applications by the day
 * they were sent and interviews by the day they take place.
 */
public class ReportDAO {

    /** One company (companyId above 0) or all (0), between two days (both included; null: no limit). */
    public record Scope(int companyId, LocalDate from, LocalDate to) {

        public static Scope all() {
            return new Scope(0, null, null);
        }

        /** SQL conditions for the column "time" and the company column, with their values added to the list. */
        String where(String time, String company, List<Object> values) {
            StringBuilder sql = new StringBuilder(" WHERE 1 = 1");
            if (companyId > 0) {
                sql.append(" AND ").append(company).append(" = ?");
                values.add(companyId);
            }
            sql.append(range(time, values));
            return sql.toString();
        }

        /** " AND time >= from AND time < to + 1 day" for the parts of the range that are set. */
        String range(String time, List<Object> values) {
            StringBuilder sql = new StringBuilder();
            if (from != null) {
                sql.append(" AND ").append(time).append(" >= ?");
                values.add(Date.valueOf(from));
            }
            if (to != null) {
                sql.append(" AND ").append(time).append(" < ?");
                values.add(Date.valueOf(to.plusDays(1)));
            }
            return sql.toString();
        }

        public boolean hasRange() {
            return from != null || to != null;
        }
    }

    /** One company in the Admin's report. */
    public record CompanyReport(int companyId, String name, boolean suspended, int vacancies, int applications,
            int interviews, int selected) {
    }

    /** The states a vacancy is shown in, in the order of the reports. */
    public static final List<String> VACANCY_STATES = List.of("PENDING_APPROVAL", "OPEN", "EXPIRED", "CLOSED",
            "REJECTED");

    private static final String STATE =
            "CASE WHEN j.status = 'Open' AND j.deadline < CURRENT_DATE THEN 'EXPIRED'"
            + " ELSE UPPER(REPLACE(j.status, ' ', '_')) END";

    /** Vacancies posted in the range, by state. */
    public Map<String, Integer> vacancyStates(Connection con, Scope scope) throws SQLException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String state : VACANCY_STATES) {
            counts.put(state, 0);
        }
        List<Object> values = new ArrayList<>();
        String sql = "SELECT " + STATE + " AS state, COUNT(*) FROM jobs j"
                + scope.where("j.created_at", "j.company_id", values) + " GROUP BY state";
        try (PreparedStatement ps = prepare(con, sql, values); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.merge(rs.getString(1), rs.getInt(2), Integer::sum);
            }
        }
        return counts;
    }

    /** Applications sent in the range, by status. */
    public Map<ApplicationStatus, Integer> applications(Connection con, Scope scope) throws SQLException {
        Map<ApplicationStatus, Integer> counts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            counts.put(status, 0);
        }
        List<Object> values = new ArrayList<>();
        String sql = "SELECT a.status, COUNT(*) FROM applications a JOIN jobs j ON j.job_id = a.job_id"
                + scope.where("a.applied_at", "j.company_id", values) + " GROUP BY a.status";
        try (PreparedStatement ps = prepare(con, sql, values); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(ApplicationStatus.fromDbValue(rs.getString(1)), rs.getInt(2));
            }
        }
        return counts;
    }

    /** Interviews taking place in the range, by status, with the average score of the evaluated ones. */
    public InterviewSummary interviews(Connection con, Scope scope) throws SQLException {
        List<Object> values = new ArrayList<>();
        String sql = "SELECT COALESCE(SUM(i.interview_status = 'Scheduled'), 0),"
                + " COALESCE(SUM(i.interview_status = 'Completed'), 0),"
                + " COALESCE(SUM(i.interview_status = 'Cancelled'), 0), AVG(i.evaluation_score)"
                + " FROM interviews i JOIN applications a ON a.application_id = i.application_id"
                + " JOIN jobs j ON j.job_id = a.job_id" + scope.where("i.interview_at", "j.company_id", values);
        try (PreparedStatement ps = prepare(con, sql, values); ResultSet rs = ps.executeQuery()) {
            rs.next();
            double average = rs.getDouble(4);
            String score = rs.wasNull() ? null : String.format(java.util.Locale.ROOT, "%.1f", average);
            return new InterviewSummary(rs.getInt(1), rs.getInt(2), rs.getInt(3), score);
        }
    }

    /**
     * The company's vacancies with their applications by status, newest first.
     * With a range, applications count only when sent in it, and a vacancy is
     * listed when it was posted in the range or has applications in it.
     */
    public List<VacancyReport> vacancies(Connection con, Scope scope) throws SQLException {
        List<Object> values = new ArrayList<>();
        String join = scope.range("a.applied_at", values);
        values.add(scope.companyId());
        String sql = "SELECT j.job_id, j.job_title, " + STATE + " AS state, COUNT(a.application_id) AS total,"
                + " COALESCE(SUM(a.status = 'Submitted'), 0) AS submitted,"
                + " COALESCE(SUM(a.status = 'Shortlisted'), 0) AS shortlisted,"
                + " COALESCE(SUM(a.status = 'Interview Scheduled'), 0) AS interview,"
                + " COALESCE(SUM(a.status = 'Selected'), 0) AS selected,"
                + " COALESCE(SUM(a.status = 'Rejected'), 0) AS rejected,"
                + " COALESCE(SUM(a.status = 'On Hold'), 0) AS on_hold,"
                + " COALESCE(SUM(a.status = 'Withdrawn'), 0) AS withdrawn, j.created_at"
                + " FROM jobs j LEFT JOIN applications a ON a.job_id = j.job_id" + join
                + " WHERE j.company_id = ?"
                + " GROUP BY j.job_id, j.job_title, state, j.created_at";
        if (scope.hasRange()) {
            // Listed when it has applications in the range, or was posted in it.
            sql += " HAVING total > 0 OR (1 = 1" + scope.range("j.created_at", values) + ")";
        }
        sql += " ORDER BY j.created_at DESC, j.job_id DESC";
        List<VacancyReport> report = new ArrayList<>();
        try (PreparedStatement ps = prepare(con, sql, values); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                report.add(new VacancyReport(rs.getInt("job_id"), rs.getString("job_title"), rs.getString("state"),
                        rs.getInt("total"), rs.getInt("submitted"), rs.getInt("shortlisted"), rs.getInt("interview"),
                        rs.getInt("selected"), rs.getInt("rejected"), rs.getInt("on_hold"), rs.getInt("withdrawn")));
            }
        }
        return report;
    }

    /** Every company with its vacancies, applications, interviews and selections in the range (Admin). */
    public List<CompanyReport> companies(Connection con, Scope scope) throws SQLException {
        List<Object> values = new ArrayList<>();
        String jobs = "(SELECT COUNT(*) FROM jobs j WHERE j.company_id = c.company_id"
                + scope.range("j.created_at", values) + ")";
        String applications = "(SELECT COUNT(*) FROM applications a JOIN jobs j ON j.job_id = a.job_id"
                + " WHERE j.company_id = c.company_id" + scope.range("a.applied_at", values) + ")";
        String interviews = "(SELECT COUNT(*) FROM interviews i JOIN applications a"
                + " ON a.application_id = i.application_id JOIN jobs j ON j.job_id = a.job_id"
                + " WHERE j.company_id = c.company_id" + scope.range("i.interview_at", values) + ")";
        String selected = "(SELECT COUNT(*) FROM applications a JOIN jobs j ON j.job_id = a.job_id"
                + " WHERE j.company_id = c.company_id AND a.status = 'Selected'"
                + scope.range("a.applied_at", values) + ")";
        String sql = "SELECT c.company_id, c.company_name, c.status, " + jobs + " AS vacancies, " + applications
                + " AS applications, " + interviews + " AS interviews, " + selected + " AS selected"
                + " FROM companies c ORDER BY applications DESC, vacancies DESC, c.company_name, c.company_id";
        List<CompanyReport> list = new ArrayList<>();
        try (PreparedStatement ps = prepare(con, sql, values); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new CompanyReport(rs.getInt("company_id"), rs.getString("company_name"),
                        "Suspended".equals(rs.getString("status")), rs.getInt("vacancies"),
                        rs.getInt("applications"), rs.getInt("interviews"), rs.getInt("selected")));
            }
        }
        return list;
    }

    /** Companies by status (ACTIVE, SUSPENDED), for the Admin dashboard. */
    public Map<String, Integer> companyStates(Connection con) throws SQLException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("ACTIVE", 0);
        counts.put("SUSPENDED", 0);
        try (PreparedStatement ps = con.prepareStatement("SELECT UPPER(status), COUNT(*) FROM companies GROUP BY status");
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getString(1), rs.getInt(2));
            }
        }
        return counts;
    }

    private static PreparedStatement prepare(Connection con, String sql, List<Object> values) throws SQLException {
        PreparedStatement ps = con.prepareStatement(sql);
        for (int i = 0; i < values.size(); i++) {
            ps.setObject(i + 1, values.get(i));
        }
        return ps;
    }
}
