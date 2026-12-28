package com.sirahub.dao;

import com.sirahub.model.Role;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Table announcements: what the Admin sends to all members or to one role
 * (FR-45). Every member it reaches also gets an in-app notification that opens
 * the announcements page. Writes run in the caller's transaction.
 */
public class AnnouncementDAO {

    /** The page a member opens from the notification. */
    public static final String PAGE = "/announcements";

    private static final String INSERT =
            "INSERT INTO announcements (admin_id, admin_name, audience, subject, message)"
            + " SELECT user_id, full_name, ?, ?, ? FROM users WHERE user_id = ?";

    /** Active, open accounts of the audience (null: everyone), except the Admin who sends it. */
    private static final String NOTIFY =
            "INSERT INTO notifications (user_id, actor_id, title, message, link_url)"
            + " SELECT user_id, ?, ?, ?, ? FROM users"
            + " WHERE account_status = 'Active' AND closed_at IS NULL AND user_id <> ? AND (? IS NULL OR role = ?)";

    private static final String SET_RECIPIENTS =
            "UPDATE announcements SET recipients = ? WHERE announcement_id = ?";

    private static final String COLUMNS =
            "SELECT announcement_id, admin_name, audience, subject, message, recipients, created_at FROM announcements";

    /** Saves the announcement, notifies its audience and returns how many members it reached. */
    public int send(Connection con, int adminId, Role audience, String subject, String message) throws SQLException {
        int id;
        try (PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, audience == null ? "All" : audience.getDbValue());
            ps.setString(2, subject);
            ps.setString(3, message);
            ps.setInt(4, adminId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("The announcement could not be saved, admin_id=" + adminId);
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                id = keys.getInt(1);
            }
        }
        int reached;
        try (PreparedStatement ps = con.prepareStatement(NOTIFY)) {
            String role = audience == null ? null : audience.getDbValue();
            ps.setInt(1, adminId);
            ps.setString(2, subject);
            ps.setString(3, message);
            ps.setString(4, PAGE + "#announcement-" + id);
            ps.setInt(5, adminId);
            ps.setString(6, role);
            ps.setString(7, role);
            reached = ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement(SET_RECIPIENTS)) {
            ps.setInt(1, reached);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
        return reached;
    }

    /** Every announcement, newest first, for the Admin. */
    public AdminDAO.Page<Announcement> findAll(Connection con, int page) throws SQLException {
        return find(con, "", List.of(), page);
    }

    /** The announcements a member of this role was meant to see, newest first. */
    public AdminDAO.Page<Announcement> findFor(Connection con, Role role, int page) throws SQLException {
        return find(con, " WHERE audience IN ('All', ?)", List.of(role.getDbValue()), page);
    }

    private AdminDAO.Page<Announcement> find(Connection con, String where, List<Object> values, int page)
            throws SQLException {
        int total;
        try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM announcements" + where)) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                total = rs.getInt(1);
            }
        }
        AdminDAO.Page<Announcement> result = new AdminDAO.Page<>(total, page);
        List<Object> all = new ArrayList<>(values);
        all.add(AdminDAO.PAGE_SIZE);
        all.add(result.offset());
        try (PreparedStatement ps = con.prepareStatement(COLUMNS + where
                + " ORDER BY created_at DESC, announcement_id DESC LIMIT ? OFFSET ?")) {
            bind(ps, all);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Announcement a = new Announcement();
                    a.id = rs.getInt("announcement_id");
                    a.adminName = rs.getString("admin_name");
                    String audience = rs.getString("audience");
                    a.audience = "All".equals(audience) ? "ALL" : Role.fromDbValue(audience).name();
                    a.subject = rs.getString("subject");
                    a.message = rs.getString("message");
                    a.recipients = rs.getInt("recipients");
                    Timestamp at = rs.getTimestamp("created_at");
                    a.sentAt = at == null ? null : at.toLocalDateTime();
                    result.getItems().add(a);
                }
            }
        }
        return result;
    }

    private static void bind(PreparedStatement ps, List<Object> values) throws SQLException {
        for (int i = 0; i < values.size(); i++) {
            ps.setObject(i + 1, values.get(i));
        }
    }

    /** One announcement. audience is ALL or a Role name. */
    public static class Announcement {
        private int id;
        private String adminName;
        private String audience;
        private String subject;
        private String message;
        private int recipients;
        private LocalDateTime sentAt;

        public int getId() { return id; }
        public String getAdminName() { return adminName; }
        public String getAudience() { return audience; }
        public String getSubject() { return subject; }
        public String getMessage() { return message; }
        public int getRecipients() { return recipients; }
        public LocalDateTime getSentAt() { return sentAt; }
    }
}
