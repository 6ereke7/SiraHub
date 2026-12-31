package com.sirahub.service;

import com.sirahub.dao.NotificationDAO;
import com.sirahub.dao.WorkStatsDAO;
import com.sirahub.dao.WorkStatsDAO.Metric;
import com.sirahub.model.ApplicationStatus;
import com.sirahub.model.WorkDashboard;
import com.sirahub.model.WorkDashboard.Donut;
import com.sirahub.model.WorkDashboard.LineChart;
import com.sirahub.model.WorkDashboard.Row;
import com.sirahub.model.WorkDashboard.Stat;
import com.sirahub.model.WorkLists.Announcement;
import com.sirahub.model.WorkLists.CompanyRow;
import com.sirahub.model.WorkLists.InterviewSummary;
import com.sirahub.model.WorkLists.JobHit;
import com.sirahub.model.WorkLists.MonthCount;
import com.sirahub.model.WorkLists.SeekerRow;
import com.sirahub.model.WorkLists.VacancyReport;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Employer and HR Manager dashboards and the HR Manager's pages for job
 * seekers, companies, reports and announcements. Everything is read from the
 * database for the user's own company.
 */
public class WorkDashboardService {

    /** Days of the small charts in the summary cards. */
    private static final int SPARK_DAYS = 14;
    /** Periods of the Job Performance chart, in days. */
    public static final Set<Integer> RANGES = Set.of(7, 30, 90);
    public static final int DEFAULT_RANGE = 30;
    /** Periods of the Recruitment Overview. */
    public static final List<String> PERIODS = List.of("month", "quarter", "year", "all");
    private static final int LIST_SIZE = 5;
    public static final int PAGE_SIZE = 20;
    private static final int SEARCH_SIZE = 10;
    public static final int MAX_SUBJECT = 150;
    public static final int MAX_TEXT = 1000;

    private final WorkStatsDAO dao = new WorkStatsDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    public WorkDashboard.Employer employer(int companyId, int range) throws SQLException {
        int days = RANGES.contains(range) ? range : DEFAULT_RANGE;
        try (Connection con = DBConnection.getConnection()) {
            return new WorkDashboard.Employer(stat(con, Metric.ACTIVE_JOBS, companyId),
                    stat(con, Metric.APPLICATIONS, companyId), stat(con, Metric.SHORTLISTED, companyId),
                    stat(con, Metric.INTERVIEWS, companyId), dao.latest(con, companyId, false, LIST_SIZE),
                    LineChart.of(dao.daily(con, Metric.APPLICATIONS, companyId, days), LocalDate.now()));
        }
    }

    public WorkDashboard.Hr hr(int companyId, String period) throws SQLException {
        String chosen = period != null && PERIODS.contains(period) ? period : "month";
        try (Connection con = DBConnection.getConnection()) {
            Map<ApplicationStatus, Integer> byStatus = dao.countByStatus(con, companyId, since(chosen));
            int[] stages = {
                byStatus.get(ApplicationStatus.SUBMITTED),
                byStatus.get(ApplicationStatus.SHORTLISTED) + byStatus.get(ApplicationStatus.INTERVIEW_SCHEDULED)
                        + byStatus.get(ApplicationStatus.ON_HOLD),
                byStatus.get(ApplicationStatus.SELECTED),
                byStatus.get(ApplicationStatus.REJECTED)};
            return new WorkDashboard.Hr(stat(con, Metric.SEEKERS, companyId),
                    stat(con, Metric.APPLICATIONS, companyId), stat(con, Metric.INTERVIEWS, companyId),
                    stat(con, Metric.COMPANIES, companyId), dao.latest(con, companyId, true, LIST_SIZE),
                    Donut.of(List.of("pending", "review", "selected", "rejected"), stages), chosen);
        }
    }

    /** What the search box finds: vacancies by title, applications by name or vacancy. */
    public Map<String, Object> search(int companyId, String text) throws SQLException {
        Map<String, Object> found = new HashMap<>();
        try (Connection con = DBConnection.getConnection()) {
            List<JobHit> jobs = dao.findJobs(con, companyId, text, SEARCH_SIZE);
            List<Row> applications = dao.findApplications(con, companyId, text, SEARCH_SIZE * 2);
            found.put("jobs", jobs);
            found.put("applications", applications);
        }
        return found;
    }

    public List<CompanyRow> companies(int ownCompanyId, String text, int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.findCompanies(con, ownCompanyId, text, PAGE_SIZE, offset(page));
        }
    }

    public int countCompanies(String text) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.countCompanies(con, text);
        }
    }

    public List<SeekerRow> seekers(int companyId, String text, int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.findSeekers(con, companyId, text, PAGE_SIZE, offset(page));
        }
    }

    public int countSeekers(int companyId, String text) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.countSeekers(con, companyId, text);
        }
    }

    public List<VacancyReport> vacancyReport(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.vacancyReport(con, companyId);
        }
    }

    public List<MonthCount> months(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.months(con, companyId, 6);
        }
    }

    public InterviewSummary interviews(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.interviews(con, companyId);
        }
    }

    public Map<ApplicationStatus, Integer> countByStatus(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.countByStatus(con, companyId, null);
        }
    }

    public List<Announcement> announcements(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.announcements(con, companyId, PAGE_SIZE);
        }
    }

    public int countRecipients(int companyId, int jobId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.recipients(con, companyId, jobId).size();
        }
    }

    /**
     * Sends an announcement as a notification to every active Job Seeker who
     * applied to the company (or to one of its vacancies). It is recruitment
     * news, so it is always shown, and emailed to those who chose email.
     * Returns how many people it reached.
     */
    public int announce(int companyId, int senderId, int jobId, String subject, String text)
            throws SQLException, ValidationException {
        Map<String, String> errors = new HashMap<>();
        String title = subject == null ? "" : subject.strip();
        String body = text == null ? "" : text.strip();
        if (title.isEmpty()) {
            errors.put("subject", "error.announce.subject");
        } else if (title.length() > MAX_SUBJECT) {
            errors.put("subject", "error.announce.subject.long");
        }
        if (body.isEmpty()) {
            errors.put("text", "error.announce.text");
        } else if (body.length() > MAX_TEXT) {
            errors.put("text", "error.announce.text.long");
        }
        if (title.startsWith("notify.")) {
            errors.put("subject", "error.announce.subject");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        try (Connection con = DBConnection.getConnection()) {
            List<Integer> recipients = dao.recipients(con, companyId, jobId);
            if (recipients.isEmpty()) {
                return 0;
            }
            boolean auto = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                for (int seekerId : recipients) {
                    notificationDAO.insertSeekerNews(con, seekerId, senderId, title, body,
                            WorkStatsDAO.ANNOUNCEMENT_PAGE);
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(auto);
            }
            return recipients.size();
        }
    }

    private Stat stat(Connection con, Metric metric, int companyId) throws SQLException {
        return Stat.of(dao.count(con, metric, companyId), dao.daily(con, metric, companyId, SPARK_DAYS));
    }

    /** First day of a period of the Recruitment Overview; null for all time. */
    private static LocalDate since(String period) {
        LocalDate today = LocalDate.now();
        return switch (period) {
            case "quarter" -> today.minusMonths(3).plusDays(1);
            case "year" -> today.withDayOfYear(1);
            case "all" -> null;
            default -> today.withDayOfMonth(1);
        };
    }

    private static int offset(int page) {
        return (Math.max(1, page) - 1) * PAGE_SIZE;
    }
}
