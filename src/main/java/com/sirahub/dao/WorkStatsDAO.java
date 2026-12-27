package com.sirahub.dao;

import com.sirahub.model.ApplicationStatus;
import com.sirahub.model.WorkDashboard.Row;
import com.sirahub.model.WorkLists.Announcement;
import com.sirahub.model.WorkLists.CompanyRow;
import com.sirahub.model.WorkLists.InterviewSummary;
import com.sirahub.model.WorkLists.JobHit;
import com.sirahub.model.WorkLists.MonthCount;
import com.sirahub.model.WorkLists.SeekerRow;
import com.sirahub.model.WorkLists.VacancyReport;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Figures and lists of the Employer and HR Manager pages. Everything is limited
 * to one company, whose id comes from the signed-in user and never from the
 * request; only the number and list of active companies cover all of SiraHub.
 * "Last N days" includes today, by the clock of the database server.
 */
public class WorkStatsDAO {

    /** Which figure a summary card shows. The SQL selects the rows; "ts" is the moment each row counts from. */
    public enum Metric {
        /** Open vacancies whose deadline has not passed; counted from when they were posted. */
        ACTIVE_JOBS("FROM jobs j WHERE j.company_id = ? AND j.status = 'Open' AND j.deadline >= CURRENT_DATE",
                "j.created_at", true),
        /** All applications to the company's vacancies; counted from when they arrived. */
        APPLICATIONS("FROM applications a JOIN jobs j ON j.job_id = a.job_id WHERE j.company_id = ?",
                "a.applied_at", true),
        /** Applications shortlisted now; counted from their last change. */
        SHORTLISTED("FROM applications a JOIN jobs j ON j.job_id = a.job_id WHERE j.company_id = ?"
                + " AND a.status = 'Shortlisted'", "a.updated_at", true),
        /** Planned interviews that are still to come; counted from when they were planned. */
        INTERVIEWS("FROM interviews i JOIN applications a ON a.application_id = i.application_id"
                + " JOIN jobs j ON j.job_id = a.job_id WHERE j.company_id = ? AND i.interview_status = 'Scheduled'"
                + " AND i.interview_at >= NOW()", "i.created_at", true),
        /** Different Job Seekers who applied; counted from their first application to the company. */
        SEEKERS("FROM (SELECT MIN(a.applied_at) AS first_at FROM applications a JOIN jobs j ON j.job_id = a.job_id"
                + " WHERE j.company_id = ? GROUP BY a.seeker_id) s WHERE 1 = 1", "s.first_at", true),
        /** Active companies on SiraHub; counted from when they joined. */
        COMPANIES("FROM companies c WHERE c.status = 'Active'", "c.created_at", false);

        private final String from;
        private final String moment;
        private final boolean ofCompany;

        Metric(String from, String moment, boolean ofCompany) {
            this.from = from;
            this.moment = moment;
            this.ofCompany = ofCompany;
        }
    }

    private static final String ROW_SELECT =
            "SELECT a.application_id, a.status, a.seeker_id, u.full_name, j.job_title,"
            + " (sp.photo_path IS NOT NULL AND u.hibernated_at IS NULL AND u.closed_at IS NULL) AS has_photo,"
            + " GREATEST(0, TIMESTAMPDIFF(MINUTE, a.applied_at, NOW())) AS minutes"
            + " FROM applications a JOIN jobs j ON j.job_id = a.job_id JOIN users u ON u.user_id = a.seeker_id"
            + " LEFT JOIN seeker_profiles sp ON sp.user_id = a.seeker_id WHERE j.company_id = ?";

    private static final String STATE =
            "CASE WHEN j.status = 'Open' AND j.deadline < CURRENT_DATE THEN 'EXPIRED'"
            + " ELSE UPPER(REPLACE(j.status, ' ', '_')) END";

    private static final String JOB_HITS =
            "SELECT j.job_id, j.job_title, " + STATE + " AS state, j.deadline,"
            + " (SELECT COUNT(*) FROM applications a WHERE a.job_id = j.job_id) AS applications"
            + " FROM jobs j WHERE j.company_id = ? AND j.job_title LIKE ? ESCAPE '!'"
            + " ORDER BY j.created_at DESC, j.job_id DESC LIMIT ?";

    private static final String COMPANY_ROWS =
            "SELECT c.company_id, c.company_name, c.industry, c.city, c.website, c.description,"
            + " (SELECT COUNT(*) FROM jobs j WHERE j.company_id = c.company_id AND j.status = 'Open'"
            + " AND j.deadline >= CURRENT_DATE) AS open_jobs"
            + " FROM companies c WHERE c.status = 'Active' AND (c.company_name LIKE ? ESCAPE '!'"
            + " OR c.industry LIKE ? ESCAPE '!' OR c.city LIKE ? ESCAPE '!')"
            + " ORDER BY open_jobs DESC, c.company_name, c.company_id LIMIT ? OFFSET ?";

    private static final String COUNT_COMPANIES =
            "SELECT COUNT(*) FROM companies c WHERE c.status = 'Active' AND (c.company_name LIKE ? ESCAPE '!'"
            + " OR c.industry LIKE ? ESCAPE '!' OR c.city LIKE ? ESCAPE '!')";

    private static final String SEEKER_ROWS =
            "SELECT a.seeker_id, u.full_name, sp.headline, sp.location,"
            + " (sp.photo_path IS NOT NULL AND u.hibernated_at IS NULL AND u.closed_at IS NULL) AS has_photo,"
            + " COUNT(*) AS applications, MAX(a.applied_at) AS last_applied,"
            + " SUBSTRING_INDEX(GROUP_CONCAT(a.status ORDER BY a.applied_at DESC, a.application_id DESC"
            + " SEPARATOR '|'), '|', 1) AS last_status"
            + " FROM applications a JOIN jobs j ON j.job_id = a.job_id JOIN users u ON u.user_id = a.seeker_id"
            + " LEFT JOIN seeker_profiles sp ON sp.user_id = a.seeker_id"
            + " WHERE j.company_id = ? AND u.full_name LIKE ? ESCAPE '!'"
            + " GROUP BY a.seeker_id, u.full_name, sp.headline, sp.location, has_photo"
            + " ORDER BY last_applied DESC, a.seeker_id DESC LIMIT ? OFFSET ?";

    private static final String COUNT_SEEKERS =
            "SELECT COUNT(DISTINCT a.seeker_id) FROM applications a JOIN jobs j ON j.job_id = a.job_id"
            + " JOIN users u ON u.user_id = a.seeker_id WHERE j.company_id = ? AND u.full_name LIKE ? ESCAPE '!'";

    private static final String VACANCY_REPORT =
            "SELECT j.job_id, j.job_title, " + STATE + " AS state, COUNT(a.application_id) AS total,"
            + " COALESCE(SUM(a.status = 'Submitted'), 0) AS submitted,"
            + " COALESCE(SUM(a.status = 'Shortlisted'), 0) AS shortlisted,"
            + " COALESCE(SUM(a.status = 'Interview Scheduled'), 0) AS interview,"
            + " COALESCE(SUM(a.status = 'Selected'), 0) AS selected,"
            + " COALESCE(SUM(a.status = 'Rejected'), 0) AS rejected,"
            + " COALESCE(SUM(a.status = 'On Hold'), 0) AS on_hold,"
            + " COALESCE(SUM(a.status = 'Withdrawn'), 0) AS withdrawn"
            + " FROM jobs j LEFT JOIN applications a ON a.job_id = j.job_id WHERE j.company_id = ?"
            + " GROUP BY j.job_id, j.job_title, state ORDER BY j.created_at DESC, j.job_id DESC";

    private static final String MONTHS =
            "SELECT YEAR(a.applied_at) AS y, MONTH(a.applied_at) AS m, COUNT(*)"
            + " FROM applications a JOIN jobs j ON j.job_id = a.job_id WHERE j.company_id = ?"
            + " AND a.applied_at >= ? GROUP BY y, m";

    private static final String INTERVIEW_SUMMARY =
            "SELECT COALESCE(SUM(i.interview_status = 'Scheduled'), 0), COALESCE(SUM(i.interview_status = 'Completed'), 0),"
            + " COALESCE(SUM(i.interview_status = 'Cancelled'), 0), AVG(i.evaluation_score)"
            + " FROM interviews i JOIN applications a ON a.application_id = i.application_id"
            + " JOIN jobs j ON j.job_id = a.job_id WHERE j.company_id = ?";

    /** Job Seekers an announcement reaches: active accounts that applied (to one vacancy, if given). */
    private static final String RECIPIENTS =
            "SELECT DISTINCT a.seeker_id FROM applications a JOIN jobs j ON j.job_id = a.job_id"
            + " JOIN users u ON u.user_id = a.seeker_id WHERE j.company_id = ? AND (? = 0 OR j.job_id = ?)"
            + " AND u.account_status = 'Active' AND u.closed_at IS NULL ORDER BY a.seeker_id";

    /**
     * Announcements of the company's Employer and HR Managers: news to Job
     * Seekers that link to their start page. One announcement is the rows with
     * the same sender, subject and text that were made in the same minute.
     */
    private static final String ANNOUNCEMENTS =
            "SELECT n.title, n.message, MIN(n.created_at) AS sent_at, s.full_name, COUNT(*) AS recipients"
            + " FROM notifications n JOIN users s ON s.user_id = n.actor_id"
            + " WHERE s.company_id = ? AND s.role IN ('Employer', 'HR Manager') AND n.link_url = ?"
            + " AND n.title NOT LIKE 'notify.%'"
            + " GROUP BY n.actor_id, s.full_name, n.title, n.message, DATE_FORMAT(n.created_at, '%Y-%m-%d %H:%i')"
            + " ORDER BY sent_at DESC LIMIT ?";

    /** The page an announcement opens. */
    public static final String ANNOUNCEMENT_PAGE = "/seeker?news=announcement";

    /** The number for a summary card. */
    public int count(Connection con, Metric metric, int companyId) throws SQLException {
        String select = metric == Metric.SEEKERS ? "SELECT COUNT(*) " : "SELECT COUNT(*) ";
        try (PreparedStatement ps = con.prepareStatement(select + metric.from)) {
            if (metric.ofCompany) {
                ps.setInt(1, companyId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** How many rows of the figure count from each of the last "days" days; the last value is today. */
    public int[] daily(Connection con, Metric metric, int companyId, int days) throws SQLException {
        String sql = "SELECT DATEDIFF(CURRENT_DATE, DATE(" + metric.moment + ")) AS ago, COUNT(*) " + metric.from
                + " AND " + metric.moment + " >= CURRENT_DATE - INTERVAL ? DAY GROUP BY ago";
        int[] counts = new int[days];
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            int i = 1;
            if (metric.ofCompany) {
                ps.setInt(i++, companyId);
            }
            ps.setInt(i, days - 1);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int ago = rs.getInt(1);
                    if (ago >= 0 && ago < days) {
                        counts[days - 1 - ago] += rs.getInt(2);
                    }
                }
            }
        }
        return counts;
    }

    /** The newest applications, or the newest that wait for a first decision (status Submitted). */
    public List<Row> latest(Connection con, int companyId, boolean waitingOnly, int limit) throws SQLException {
        String sql = ROW_SELECT + (waitingOnly ? " AND a.status = 'Submitted'" : "")
                + " ORDER BY a.applied_at DESC, a.application_id DESC LIMIT ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, companyId);
            ps.setInt(2, limit);
            return rows(ps);
        }
    }

    /** Applications whose applicant's name or vacancy title contains the text, newest first. */
    public List<Row> findApplications(Connection con, int companyId, String text, int limit) throws SQLException {
        String sql = ROW_SELECT + " AND (u.full_name LIKE ? ESCAPE '!' OR j.job_title LIKE ? ESCAPE '!')"
                + " ORDER BY a.applied_at DESC, a.application_id DESC LIMIT ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, companyId);
            ps.setString(2, contains(text));
            ps.setString(3, contains(text));
            ps.setInt(4, limit);
            return rows(ps);
        }
    }

    /** Applications by status, of those that arrived on or after "since" (all of them when null). */
    public Map<ApplicationStatus, Integer> countByStatus(Connection con, int companyId, LocalDate since)
            throws SQLException {
        String sql = "SELECT a.status, COUNT(*) FROM applications a JOIN jobs j ON j.job_id = a.job_id"
                + " WHERE j.company_id = ?" + (since == null ? "" : " AND a.applied_at >= ?") + " GROUP BY a.status";
        Map<ApplicationStatus, Integer> counts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            counts.put(status, 0);
        }
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, companyId);
            if (since != null) {
                ps.setDate(2, Date.valueOf(since));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    counts.put(ApplicationStatus.fromDbValue(rs.getString(1)), rs.getInt(2));
                }
            }
        }
        return counts;
    }

    /** Vacancies of the company whose title contains the text, newest first. */
    public List<JobHit> findJobs(Connection con, int companyId, String text, int limit) throws SQLException {
        List<JobHit> jobs = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(JOB_HITS)) {
            ps.setInt(1, companyId);
            ps.setString(2, contains(text));
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    jobs.add(new JobHit(rs.getInt(1), rs.getString(2), rs.getString(3),
                            rs.getDate(4).toLocalDate(), rs.getInt(5)));
                }
            }
        }
        return jobs;
    }

    /** Active companies whose name, industry or city contains the text; most open vacancies first. */
    public List<CompanyRow> findCompanies(Connection con, int ownCompanyId, String text, int limit, int offset)
            throws SQLException {
        List<CompanyRow> companies = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(COMPANY_ROWS)) {
            String pattern = contains(text);
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setInt(4, limit);
            ps.setInt(5, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    companies.add(new CompanyRow(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4),
                            rs.getString(5), rs.getString(6), rs.getInt(7), rs.getInt(1) == ownCompanyId));
                }
            }
        }
        return companies;
    }

    public int countCompanies(Connection con, String text) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT_COMPANIES)) {
            String pattern = contains(text);
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            return single(ps);
        }
    }

    /** Job Seekers who applied to the company and whose name contains the text, latest application first. */
    public List<SeekerRow> findSeekers(Connection con, int companyId, String text, int limit, int offset)
            throws SQLException {
        List<SeekerRow> seekers = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SEEKER_ROWS)) {
            ps.setInt(1, companyId);
            ps.setString(2, contains(text));
            ps.setInt(3, limit);
            ps.setInt(4, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp last = rs.getTimestamp("last_applied");
                    seekers.add(new SeekerRow(rs.getInt("seeker_id"), rs.getString("full_name"),
                            rs.getBoolean("has_photo"), rs.getString("headline"), rs.getString("location"),
                            rs.getInt("applications"), last == null ? null : last.toLocalDateTime(),
                            ApplicationStatus.fromDbValue(rs.getString("last_status"))));
                }
            }
        }
        return seekers;
    }

    public int countSeekers(Connection con, int companyId, String text) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT_SEEKERS)) {
            ps.setInt(1, companyId);
            ps.setString(2, contains(text));
            return single(ps);
        }
    }

    /** Every vacancy of the company with its applications by status, newest vacancy first. */
    public List<VacancyReport> vacancyReport(Connection con, int companyId) throws SQLException {
        List<VacancyReport> report = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(VACANCY_REPORT)) {
            ps.setInt(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    report.add(new VacancyReport(rs.getInt("job_id"), rs.getString("job_title"),
                            rs.getString("state"), rs.getInt("total"), rs.getInt("submitted"),
                            rs.getInt("shortlisted"), rs.getInt("interview"), rs.getInt("selected"),
                            rs.getInt("rejected"), rs.getInt("on_hold"), rs.getInt("withdrawn")));
                }
            }
        }
        return report;
    }

    /** Applications in each of the last "months" months, oldest first; the last is this month. */
    public List<MonthCount> months(Connection con, int companyId, int months) throws SQLException {
        LocalDate first = LocalDate.now().withDayOfMonth(1).minusMonths(months - 1L);
        int[] counts = new int[months];
        try (PreparedStatement ps = con.prepareStatement(MONTHS)) {
            ps.setInt(1, companyId);
            ps.setDate(2, Date.valueOf(first));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int index = (rs.getInt(1) - first.getYear()) * 12 + rs.getInt(2) - first.getMonthValue();
                    if (index >= 0 && index < months) {
                        counts[index] = rs.getInt(3);
                    }
                }
            }
        }
        int max = 0;
        for (int count : counts) {
            max = Math.max(max, count);
        }
        List<MonthCount> list = new ArrayList<>();
        for (int i = 0; i < months; i++) {
            LocalDate month = first.plusMonths(i);
            list.add(new MonthCount(month.getYear(), month.getMonthValue(), counts[i],
                    max == 0 ? 0 : Math.max(2, Math.round(100f * counts[i] / max))));
        }
        return list;
    }

    public InterviewSummary interviews(Connection con, int companyId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INTERVIEW_SUMMARY)) {
            ps.setInt(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                double average = rs.getDouble(4);
                String score = rs.wasNull() ? null : String.format(java.util.Locale.ROOT, "%.1f", average);
                return new InterviewSummary(rs.getInt(1), rs.getInt(2), rs.getInt(3), score);
            }
        }
    }

    /** The Job Seekers an announcement reaches; jobId 0 means every vacancy of the company. */
    public List<Integer> recipients(Connection con, int companyId, int jobId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(RECIPIENTS)) {
            ps.setInt(1, companyId);
            ps.setInt(2, jobId);
            ps.setInt(3, jobId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    public List<Announcement> announcements(Connection con, int companyId, int limit) throws SQLException {
        List<Announcement> list = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(ANNOUNCEMENTS)) {
            ps.setInt(1, companyId);
            ps.setString(2, ANNOUNCEMENT_PAGE);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Announcement(rs.getString(1), rs.getString(2),
                            rs.getTimestamp(3).toLocalDateTime(), rs.getString(4), rs.getInt(5)));
                }
            }
        }
        return list;
    }

    private static List<Row> rows(PreparedStatement ps) throws SQLException {
        List<Row> rows = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new Row(rs.getInt("application_id"), rs.getInt("seeker_id"), rs.getString("full_name"),
                        rs.getBoolean("has_photo"), rs.getString("job_title"),
                        ApplicationStatus.fromDbValue(rs.getString("status")), rs.getLong("minutes")));
            }
        }
        return rows;
    }

    private static int single(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** LIKE pattern for "contains", where % and _ typed by the user are plain characters. */
    private static String contains(String text) {
        String plain = text == null ? "" : text;
        return "%" + plain.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
