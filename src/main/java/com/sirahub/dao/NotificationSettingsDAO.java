package com.sirahub.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Settings > Notifications (table notification_settings): for each type, shown
 * in SiraHub or not, and emailed or not. A type without a row is shown and not emailed.
 */
public class NotificationSettingsDAO {

    /** What a member chose for one type. */
    public record Choice(boolean inApp, boolean email) {
        public static final Choice DEFAULT = new Choice(true, false);
    }

    private static final String FIND_ALL = "SELECT type, in_app, email FROM notification_settings WHERE user_id = ?";

    private static final String FIND_ONE =
            "SELECT in_app, email FROM notification_settings WHERE user_id = ? AND type = ?";

    private static final String SAVE =
            "INSERT INTO notification_settings (user_id, type, in_app, email) VALUES (?, ?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE in_app = VALUES(in_app), email = VALUES(email)";

    /** The member's choices by type; types not in the map have the default. */
    public Map<String, Choice> findAll(Connection con, int userId) throws SQLException {
        Map<String, Choice> choices = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement(FIND_ALL)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    choices.put(rs.getString("type"), new Choice(rs.getBoolean("in_app"), rs.getBoolean("email")));
                }
            }
        }
        return choices;
    }

    public Choice find(Connection con, int userId, String type) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_ONE)) {
            ps.setInt(1, userId);
            ps.setString(2, type);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Choice(rs.getBoolean("in_app"), rs.getBoolean("email")) : Choice.DEFAULT;
            }
        }
    }

    public void save(Connection con, int userId, String type, Choice choice) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SAVE)) {
            ps.setInt(1, userId);
            ps.setString(2, type);
            ps.setBoolean(3, choice.inApp());
            ps.setBoolean(4, choice.email());
            ps.executeUpdate();
        }
    }
}
