package com.sirahub.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * The permanent records of Admin work: vacancy_reviews (every approval and
 * rejection, FR-42) and admin_actions (every change to an account, company,
 * vacancy or category). Rows keep their own copy of names and titles and are
 * never deleted, so they stay readable after the vacancy, company or category
 * they describe is gone. Writes run in the caller's transaction.
 */
public class AuditDAO {

    /** What an Admin action changed. */
    public enum Target { USER("User"), COMPANY("Company"), VACANCY("Vacancy"), CATEGORY("Category");
        private final String dbValue;
        Target(String dbValue) { this.dbValue = dbValue; }
        public String getDbValue() { return dbValue; }
        static Target fromDbValue(String value) {
            for (Target t : values()) {
                if (t.dbValue.equals(value)) {
                    return t;
                }
            }
            throw new IllegalArgumentException("Unknown target type: " + value);
        }
    }

    private static final String INSERT_ACTION =
            "INSERT INTO admin_actions (admin_id, admin_name, action, target_type, target_id, target_label, detail)"
            + " SELECT user_id, full_name, ?, ?, ?, ?, ? FROM users WHERE user_id = ?";

    /**
     * Records the review with the vacancy's title, company and the time it was
     * last sent for review, read before the decision changes the vacancy.
     */
    private static final String INSERT_REVIEW =
            "INSERT INTO vacancy_reviews (job_id, job_title, company_id, company_name, submitted_at, admin_id,"
            + " admin_name, decision, note)"
            + " SELECT j.job_id, j.job_title, c.company_id, c.company_name, j.updated_at, a.user_id, a.full_name, ?, ?"
            + " FROM jobs j JOIN companies c ON c.company_id = j.company_id JOIN users a ON a.user_id = ?"
            + " WHERE j.job_id = ?";

    private static final String REVIEWS_FROM =
            " FROM vacancy_reviews r LEFT JOIN jobs j ON j.job_id = r.job_id"
            + " WHERE (r.job_title LIKE ? OR r.company_name LIKE ?)";

    private static final String REVIEW_COLUMNS =
            "SELECT r.review_id, r.job_id, r.job_title, r.company_id, r.company_name, r.submitted_at, r.reviewed_at,"
            + " r.admin_name, r.decision, r.note, j.status AS current_status,"
            + " j.status = 'Open' AND j.deadline < CURRENT_DATE AS expired";

    /** Records an Admin action. The Admin's name is copied from their account. */
    public void record(Connection con, int adminId, String action, Target target, int targetId, String label,
            String detail) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT_ACTION)) {
            ps.setString(1, action);
            ps.setString(2, target.getDbValue());
            ps.setInt(3, targetId);
            ps.setString(4, label == null ? "" : truncate(label, 255));
            ps.setString(5, detail);
            ps.setInt(6, adminId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("The Admin action could not be recorded, admin_id=" + adminId);
            }
        }
    }

    /** Records an approval or rejection. Call it before the vacancy's status changes. */
    public void recordReview(Connection con, int adminId, int jobId, boolean approved, String note)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT_REVIEW)) {
            ps.setString(1, approved ? "Approved" : "Rejected");
            ps.setString(2, note);
            ps.setInt(3, adminId);
            ps.setInt(4, jobId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("The review could not be recorded, job_id=" + jobId);
            }
        }
    }

    /** The approval history, newest first, by part of the title or company name and the decision (null: both). */
    public AdminDAO.Page<Review> findReviews(Connection con, String query, Boolean approved, int page)
            throws SQLException {
        List<Object> values = new ArrayList<>(List.of(AdminDAO.like(query), AdminDAO.like(query)));
        String where = "";
        if (approved != null) {
            where = " AND r.decision = ?";
            values.add(approved ? "Approved" : "Rejected");
        }
        int total;
        try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*)" + REVIEWS_FROM + where)) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                total = rs.getInt(1);
            }
        }
        AdminDAO.Page<Review> result = new AdminDAO.Page<>(total, page);
        values.add(AdminDAO.PAGE_SIZE);
        values.add(result.offset());
        try (PreparedStatement ps = con.prepareStatement(REVIEW_COLUMNS + REVIEWS_FROM + where
                + " ORDER BY r.reviewed_at DESC, r.review_id DESC LIMIT ? OFFSET ?")) {
            bind(ps, values);
            result.getItems().addAll(reviews(ps));
        }
        return result;
    }

    /** All reviews of one vacancy, newest first. */
    public List<Review> findReviewsOfJob(Connection con, int jobId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(REVIEW_COLUMNS
                + " FROM vacancy_reviews r LEFT JOIN jobs j ON j.job_id = r.job_id WHERE r.job_id = ?"
                + " ORDER BY r.reviewed_at DESC, r.review_id DESC")) {
            ps.setInt(1, jobId);
            return reviews(ps);
        }
    }

    /** The action log, newest first, optionally of one kind of target or one target (targetId 0: all). */
    public AdminDAO.Page<Action> findActions(Connection con, Target target, int targetId, int page)
            throws SQLException {
        List<Object> values = new ArrayList<>();
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        if (target != null) {
            where.append(" AND target_type = ?");
            values.add(target.getDbValue());
            if (targetId > 0) {
                where.append(" AND target_id = ?");
                values.add(targetId);
            }
        }
        int total;
        try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM admin_actions" + where)) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                total = rs.getInt(1);
            }
        }
        AdminDAO.Page<Action> result = new AdminDAO.Page<>(total, page);
        values.add(AdminDAO.PAGE_SIZE);
        values.add(result.offset());
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT action_id, admin_name, action, target_type, target_id, target_label, detail, created_at,"
                // Whether the target still exists, so a page links only to records that are there.
                + " CASE target_type"
                + " WHEN 'User' THEN EXISTS (SELECT 1 FROM users u WHERE u.user_id = target_id)"
                + " WHEN 'Company' THEN EXISTS (SELECT 1 FROM companies c WHERE c.company_id = target_id)"
                + " WHEN 'Vacancy' THEN EXISTS (SELECT 1 FROM jobs j WHERE j.job_id = target_id)"
                + " ELSE EXISTS (SELECT 1 FROM job_categories k WHERE k.category_id = target_id) END AS target_exists"
                + " FROM admin_actions" + where + " ORDER BY created_at DESC, action_id DESC LIMIT ? OFFSET ?")) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Action a = new Action();
                    a.actionId = rs.getInt("action_id");
                    a.adminName = rs.getString("admin_name");
                    a.action = rs.getString("action");
                    a.target = Target.fromDbValue(rs.getString("target_type"));
                    a.targetId = rs.getInt("target_id");
                    a.targetLabel = rs.getString("target_label");
                    a.detail = rs.getString("detail");
                    a.at = time(rs.getTimestamp("created_at"));
                    a.targetExists = rs.getBoolean("target_exists");
                    result.getItems().add(a);
                }
            }
        }
        return result;
    }

    private static List<Review> reviews(PreparedStatement ps) throws SQLException {
        List<Review> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Review r = new Review();
                r.reviewId = rs.getInt("review_id");
                r.jobId = rs.getInt("job_id");
                r.jobTitle = rs.getString("job_title");
                r.companyId = rs.getInt("company_id");
                r.companyName = rs.getString("company_name");
                r.submittedAt = time(rs.getTimestamp("submitted_at"));
                r.reviewedAt = time(rs.getTimestamp("reviewed_at"));
                r.adminName = rs.getString("admin_name");
                r.approved = "Approved".equals(rs.getString("decision"));
                r.note = rs.getString("note");
                String status = rs.getString("current_status");
                r.currentState = status == null ? "DELETED"
                        : rs.getBoolean("expired") ? "EXPIRED"
                        : status.toUpperCase(java.util.Locale.ROOT).replace(' ', '_');
                list.add(r);
            }
        }
        return list;
    }

    private static void bind(PreparedStatement ps, List<Object> values) throws SQLException {
        for (int i = 0; i < values.size(); i++) {
            ps.setObject(i + 1, values.get(i));
        }
    }

    private static LocalDateTime time(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }

    private static String truncate(String s, int max) {
        return s.codePointCount(0, s.length()) <= max ? s : s.substring(0, s.offsetByCodePoints(0, max));
    }

    /** One approval or rejection. */
    public static class Review {
        private int reviewId;
        private int jobId;
        private String jobTitle;
        private int companyId;
        private String companyName;
        private LocalDateTime submittedAt;
        private LocalDateTime reviewedAt;
        private String adminName;
        private boolean approved;
        private String note;
        private String currentState;

        public int getReviewId() { return reviewId; }
        public int getJobId() { return jobId; }
        public String getJobTitle() { return jobTitle; }
        public int getCompanyId() { return companyId; }
        public String getCompanyName() { return companyName; }
        public LocalDateTime getSubmittedAt() { return submittedAt; }
        public LocalDateTime getReviewedAt() { return reviewedAt; }
        public String getAdminName() { return adminName; }
        public boolean isApproved() { return approved; }
        public String getNote() { return note; }
        /** PENDING_APPROVAL, OPEN, EXPIRED, CLOSED, REJECTED, or DELETED when the vacancy no longer exists. */
        public String getCurrentState() { return currentState; }
        public boolean isDeleted() { return "DELETED".equals(currentState); }
    }

    /** One recorded Admin action. */
    public static class Action {
        private int actionId;
        private String adminName;
        private String action;
        private Target target;
        private int targetId;
        private String targetLabel;
        private String detail;
        private LocalDateTime at;
        private boolean targetExists;

        public int getActionId() { return actionId; }
        public String getAdminName() { return adminName; }
        /** For example "user.block"; the pages show it with the text key "audit.user.block". */
        public String getAction() { return action; }
        public Target getTarget() { return target; }
        public int getTargetId() { return targetId; }
        public String getTargetLabel() { return targetLabel; }
        public String getDetail() { return detail; }
        public LocalDateTime getAt() { return at; }
        /** False once the account, company, vacancy or category was deleted; the record stays. */
        public boolean isTargetExists() { return targetExists; }
    }
}
