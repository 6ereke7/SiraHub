package com.sirahub.dao;

import com.sirahub.model.Rejection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

/**
 * Database access for the notifications table (FR-46). The jobs table has no
 * column for a rejection reason, so the reason is the message of the
 * notification to the Employer, and link_url says which vacancy it belongs to.
 */
public class NotificationDAO {

    private static final String REJECTION_TITLE = "Vacancy not approved";

    private static final String INSERT =
            "INSERT INTO notifications (user_id, title, message, link_url) VALUES (?, ?, ?, ?)";

    private static final String FIND_REJECTION =
            "SELECT message, DATE(created_at) AS rejected_on FROM notifications"
            + " WHERE user_id = ? AND link_url = ? AND title = ? ORDER BY notification_id DESC LIMIT 1";

    /** Tells the Employer why the vacancy was rejected. */
    public void insertRejection(Connection con, int employerId, int jobId, String reason) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            ps.setInt(1, employerId);
            ps.setString(2, REJECTION_TITLE);
            ps.setString(3, reason);
            ps.setString(4, vacancyPage(jobId));
            ps.executeUpdate();
        }
    }

    /** Finds the latest rejection of a vacancy, or returns null. */
    public Rejection findLastRejection(Connection con, int employerId, int jobId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_REJECTION)) {
            ps.setInt(1, employerId);
            ps.setString(2, vacancyPage(jobId));
            ps.setString(3, REJECTION_TITLE);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? new Rejection(rs.getString("message"), rs.getObject("rejected_on", LocalDate.class)) : null;
            }
        }
    }

    /** The Employer's page of the vacancy, without the context path. */
    private static String vacancyPage(int jobId) {
        return "/employer/vacancy?id=" + jobId;
    }
}
