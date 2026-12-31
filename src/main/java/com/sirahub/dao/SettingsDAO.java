package com.sirahub.dao;

import com.sirahub.model.UserSettings;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * The Settings choices of members (table user_settings). A member without a
 * row has the defaults, which are also the column defaults.
 */
public class SettingsDAO {

    private static final String FIND =
            "SELECT theme, language, email_language, feed_order, profile_visibility, show_online, read_receipts,"
            + " notify_likes, notify_comments, notify_reposts, notify_messages, notify_network"
            + " FROM user_settings WHERE user_id = ?";

    private static final String SAVE =
            "INSERT INTO user_settings (user_id, theme, language, email_language, feed_order, profile_visibility,"
            + " show_online, read_receipts, notify_likes, notify_comments, notify_reposts, notify_messages,"
            + " notify_network) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE theme = VALUES(theme), language = VALUES(language),"
            + " email_language = VALUES(email_language), feed_order = VALUES(feed_order),"
            + " profile_visibility = VALUES(profile_visibility), show_online = VALUES(show_online),"
            + " read_receipts = VALUES(read_receipts), notify_likes = VALUES(notify_likes),"
            + " notify_comments = VALUES(notify_comments), notify_reposts = VALUES(notify_reposts),"
            + " notify_messages = VALUES(notify_messages), notify_network = VALUES(notify_network)";

    /** Both members allow read receipts: no row means yes. Parameters: member, other. */
    private static final String RECEIPTS =
            "SELECT COUNT(*) FROM user_settings WHERE user_id IN (?, ?) AND read_receipts = 0";

    public UserSettings find(Connection con, int userId) throws SQLException {
        UserSettings settings = new UserSettings(userId);
        try (PreparedStatement ps = con.prepareStatement(FIND)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    settings.setTheme(rs.getString("theme"));
                    settings.setLanguage(rs.getString("language"));
                    settings.setEmailLanguage(rs.getString("email_language"));
                    settings.setFeedOrder(rs.getString("feed_order"));
                    settings.setProfileVisibility(rs.getString("profile_visibility"));
                    settings.setShowOnline(rs.getBoolean("show_online"));
                    settings.setReadReceipts(rs.getBoolean("read_receipts"));
                    settings.setNotifyLikes(rs.getBoolean("notify_likes"));
                    settings.setNotifyComments(rs.getBoolean("notify_comments"));
                    settings.setNotifyReposts(rs.getBoolean("notify_reposts"));
                    settings.setNotifyMessages(rs.getBoolean("notify_messages"));
                    settings.setNotifyNetwork(rs.getBoolean("notify_network"));
                }
            }
        }
        return settings;
    }

    public void save(Connection con, UserSettings s) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SAVE)) {
            ps.setInt(1, s.getUserId());
            ps.setString(2, s.getTheme());
            ps.setString(3, s.getLanguage());
            ps.setString(4, s.getEmailLanguage());
            ps.setString(5, s.getFeedOrder());
            ps.setString(6, s.getProfileVisibility());
            ps.setBoolean(7, s.isShowOnline());
            ps.setBoolean(8, s.isReadReceipts());
            ps.setBoolean(9, s.isNotifyLikes());
            ps.setBoolean(10, s.isNotifyComments());
            ps.setBoolean(11, s.isNotifyReposts());
            ps.setBoolean(12, s.isNotifyMessages());
            ps.setBoolean(13, s.isNotifyNetwork());
            ps.executeUpdate();
        }
    }

    /** True if neither member turned read receipts off. */
    public boolean readReceipts(Connection con, int userId, int otherId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(RECEIPTS)) {
            ps.setInt(1, userId);
            ps.setInt(2, otherId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) == 0;
            }
        }
    }

    /** True if the member wants this kind of member notification in SiraHub (Settings > Notifications). */
    public boolean wants(Connection con, int userId, String titleKey) throws SQLException {
        return new NotificationSettingsDAO().find(con, userId,
                com.sirahub.model.NotificationTypes.typeOf(titleKey)).inApp();
    }

    /** Whether the member shares the whole profile only with connections. */
    public boolean connectionsOnly(Connection con, int userId) throws SQLException {
        return "Connections".equals(find(con, userId).getProfileVisibility());
    }
}
