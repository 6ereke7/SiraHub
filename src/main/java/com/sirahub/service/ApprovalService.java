package com.sirahub.service;

import com.sirahub.dao.CompanyDAO;
import com.sirahub.dao.JobDAO;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.dao.UserDAO;
import com.sirahub.model.Company;
import com.sirahub.model.Job;
import com.sirahub.model.JobPage;
import com.sirahub.model.JobStatus;
import com.sirahub.model.Rejection;
import com.sirahub.model.User;
import com.sirahub.util.DBConnection;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/** The Admin's decisions about vacancies that wait for approval (FR-42). */
public class ApprovalService {

    /** What happened to a decision. Only DONE changes anything. */
    public enum Result {
        DONE,
        /** There is no such vacancy. */
        MISSING,
        /** It does not wait for approval, for example because it was decided already. */
        DECIDED,
        /** The Employer changed it after the Admin opened the page. */
        CHANGED,
        /** Its deadline has passed, so visitors would not see it. */
        EXPIRED,
        /** Its company is suspended. */
        SUSPENDED
    }

    private static final int MAX_REASON_LENGTH = 1000;

    private static final Logger LOG = Logger.getLogger(ApprovalService.class.getName());

    private final JobDAO jobDAO = new JobDAO();
    private final CompanyDAO companyDAO = new CompanyDAO();
    private final UserDAO userDAO = new UserDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final com.sirahub.dao.AuditDAO auditDAO = new com.sirahub.dao.AuditDAO();

    public int countPending() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return jobDAO.countPending(con);
        }
    }

    /** Returns one page of the vacancies that wait for approval, longest waiting first. */
    public JobPage findPending(int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = jobDAO.countPending(con);
            int pageCount = Math.max(1, (total + JobService.PAGE_SIZE - 1) / JobService.PAGE_SIZE);
            int current = Math.min(Math.max(page, 1), pageCount);
            List<Job> jobs = jobDAO.findPending(con, JobService.PAGE_SIZE, (current - 1) * JobService.PAGE_SIZE);
            return new JobPage(jobs, total, current, pageCount);
        }
    }

    /** Returns a vacancy of any company, or null. */
    public Job find(int jobId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return jobDAO.findById(con, jobId);
        }
    }

    public Company findCompany(Job vacancy) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return companyDAO.findById(con, vacancy.getCompanyId());
        }
    }

    /** Returns the Employer who added the vacancy, without the password hash. */
    public User findEmployer(Job vacancy) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            User employer = userDAO.findById(con, vacancy.getPostedBy());
            if (employer != null) {
                employer.setPasswordHash(null);
            }
            return employer;
        }
    }

    /** Returns the latest rejection, which can be older than the last change. Null if there was none. */
    public Rejection findLastRejection(Job vacancy) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return notificationDAO.findLastRejection(con, vacancy.getPostedBy(), vacancy.getJobId());
        }
    }

    /** Makes a vacancy public. */
    public Result approve(int adminId, int jobId, String version) throws SQLException {
        return decide(adminId, jobId, version, JobStatus.OPEN, null);
    }

    /** Rejects a vacancy and tells the Employer why. The reason is required. */
    public Result reject(int adminId, int jobId, String version, Map<String, String> input)
            throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        String reason = form.text("reason", MAX_REASON_LENGTH, true);
        form.throwIfInvalid();
        return decide(adminId, jobId, version, JobStatus.REJECTED, reason);
    }

    /**
     * Identifies the content of a vacancy. The Admin's page sends it back with
     * the decision, so nobody approves a text that they have not seen.
     */
    public static String version(Job vacancy) {
        try {
            byte[] content = VacancyService.toForm(vacancy).toString().getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java has SHA-256.", e);
        }
    }

    private Result decide(int adminId, int jobId, String version, JobStatus decision, String reason)
            throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                // Two Admins, or an Admin and the Employer, take turns here.
                jobDAO.lock(con, jobId);
                Job vacancy = jobDAO.findById(con, jobId);
                Result result = check(con, vacancy, version, decision);
                if (result == Result.DONE) {
                    // The permanent history (FR-42), before the status changes: it keeps the title,
                    // company and submission time as the Admin saw them.
                    boolean approved = decision == JobStatus.OPEN;
                    auditDAO.recordReview(con, adminId, jobId, approved, reason);
                    auditDAO.record(con, adminId, approved ? "vacancy.approve" : "vacancy.reject",
                            com.sirahub.dao.AuditDAO.Target.VACANCY, jobId, vacancy.getTitle(), reason);
                    if (!jobDAO.decide(con, jobId, decision)) {
                        throw new SQLException("The locked vacancy could not be changed, job_id=" + jobId);
                    }
                    if (decision == JobStatus.REJECTED) {
                        notificationDAO.insertRejection(con, vacancy, reason);
                    } else {
                        notificationDAO.insertApproved(con, vacancy);
                        // Settings > Notifications > Pages: Job Seekers who follow the company.
                        String company = companyDAO.findById(con, vacancy.getCompanyId()).getName();
                        for (int follower : new com.sirahub.dao.FollowDAO().findFollowerIds(con, vacancy.getCompanyId())) {
                            notificationDAO.insertMemberNews(con, follower, 0, "notify.company.job", company,
                                    vacancy.getTitle(), "/seeker/apply?job=" + jobId);
                        }
                    }
                }
                con.commit();
                if (result == Result.DONE) {
                    LOG.info("Vacancy decision: " + decision.getDbValue() + ", job_id=" + jobId
                            + ", admin user_id=" + adminId);
                }
                return result;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    private Result check(Connection con, Job vacancy, String version, JobStatus decision) throws SQLException {
        if (vacancy == null) {
            return Result.MISSING;
        }
        if (!vacancy.isPending()) {
            return Result.DECIDED;
        }
        if (!version(vacancy).equals(version)) {
            return Result.CHANGED;
        }
        if (decision == JobStatus.OPEN) {
            if (vacancy.getDeadline().isBefore(LocalDate.now())) {
                return Result.EXPIRED;
            }
            if (companyDAO.findById(con, vacancy.getCompanyId()).isSuspended()) {
                return Result.SUSPENDED;
            }
        }
        return Result.DONE;
    }
}
