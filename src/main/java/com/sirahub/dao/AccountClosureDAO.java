package com.sirahub.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Closes a Job Seeker's account (Settings > Close account): deletes the
 * member's personal data and leaves a row that no one can sign in to. The
 * applications stay, because they are the companies' recruitment records;
 * they then show the name "Closed account". Run inside one transaction.
 */
public class AccountClosureDAO {

    /** The stored files of the member. Read them before close() deletes the rows. */
    public record Files(String photo, String cover, String cv, List<String> postMedia, List<String> attachments,
            List<String> eventBanners) {
    }

    private static final String PROFILE_FILES =
            "SELECT photo_path, cover_path, resume_path FROM seeker_profiles WHERE user_id = ?";

    private static final String POST_FILES =
            "SELECT media_path FROM posts WHERE (user_id = ? OR group_id IN"
            + " (SELECT group_id FROM member_groups WHERE owner_id = ?)) AND media_path IS NOT NULL";

    private static final String EVENT_FILES =
            "SELECT banner_path FROM events WHERE organizer_id = ? AND banner_path IS NOT NULL";

    private static final String MESSAGE_FILES =
            "SELECT attachment_path FROM messages WHERE (sender_id = ? OR recipient_id = ?)"
            + " AND attachment_path IS NOT NULL";

    /** Each statement takes the member's id as every parameter. In this order. */
    private static final String[] DELETES = {
        "DELETE FROM post_likes WHERE user_id = ?",
        // The member's groups go with their members, requests and posts (ON DELETE CASCADE).
        "DELETE FROM member_groups WHERE owner_id = ?",
        "DELETE FROM group_members WHERE user_id = ?",
        // The member's events go with their answers.
        "DELETE FROM events WHERE organizer_id = ?",
        "DELETE FROM event_attendees WHERE user_id = ?",
        "DELETE FROM member_follows WHERE follower_id = ? OR followee_id = ?",
        "DELETE FROM notification_settings WHERE user_id = ?",
        // Replies of others to the member's comments go with them (ON DELETE CASCADE).
        "DELETE FROM post_comments WHERE user_id = ?",
        // Reposts of the member's posts by others go with them (ON DELETE CASCADE).
        "DELETE FROM posts WHERE user_id = ?",
        "DELETE FROM post_impressions WHERE viewer_id = ?",
        "DELETE FROM connections WHERE requester_id = ? OR addressee_id = ?",
        "DELETE FROM messages WHERE sender_id = ? OR recipient_id = ?",
        // The member's own notifications, and those that name the member to others.
        "DELETE FROM notifications WHERE user_id = ? OR actor_id = ?",
        "DELETE FROM company_follows WHERE user_id = ?",
        "DELETE FROM profile_views WHERE profile_id = ? OR viewer_id = ?",
        "DELETE FROM search_appearances WHERE profile_id = ? OR searcher_id = ?",
        "DELETE FROM profile_education WHERE user_id = ?",
        "DELETE FROM profile_experience WHERE user_id = ?",
        "DELETE FROM profile_links WHERE user_id = ?",
        "DELETE FROM profile_items WHERE user_id = ?",
        "UPDATE seeker_profiles SET headline = NULL, about = NULL, location = NULL, photo_path = NULL,"
            + " cover_path = NULL, open_to_work = 0, open_roles = NULL, open_locations = NULL,"
            + " open_workplaces = NULL, open_audience = 'Recruiters', education = NULL, skills = NULL,"
            + " experience_years = 0, resume_path = NULL WHERE user_id = ?",
        "DELETE FROM user_settings WHERE user_id = ?",
    };

    /**
     * The account row keeps its id for the applications. The email is replaced,
     * so the address can register again; the password can match nothing.
     */
    private static final String CLOSE_USER =
            "UPDATE users SET full_name = 'Closed account', email = CONCAT('closed-', user_id, '@closed.invalid'),"
            + " password_hash = '!closed', phone = NULL, account_status = 'Inactive', email_verified_at = NULL,"
            + " verify_token_hash = NULL, verify_expires = NULL, reset_token_hash = NULL, reset_expires = NULL,"
            + " hibernated_at = NULL, closed_at = NOW()"
            + " WHERE user_id = ? AND role = 'Job Seeker' AND closed_at IS NULL";

    public Files files(Connection con, int userId) throws SQLException {
        String photo = null;
        String cover = null;
        String cv = null;
        try (PreparedStatement ps = con.prepareStatement(PROFILE_FILES)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    photo = rs.getString(1);
                    cover = rs.getString(2);
                    cv = rs.getString(3);
                }
            }
        }
        return new Files(photo, cover, cv, strings(con, POST_FILES, userId, 2),
                strings(con, MESSAGE_FILES, userId, 2), strings(con, EVENT_FILES, userId, 1));
    }

    /** Deletes the data and closes the row. Returns false if the account was not an open Job Seeker account. */
    public boolean close(Connection con, int userId) throws SQLException {
        for (String sql : DELETES) {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                // Every parameter is the member's id; none of these statements has a ? in a text.
                int parameters = (int) sql.chars().filter(ch -> ch == '?').count();
                for (int i = 1; i <= parameters; i++) {
                    ps.setInt(i, userId);
                }
                ps.executeUpdate();
            }
        }
        try (PreparedStatement ps = con.prepareStatement(CLOSE_USER)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() == 1;
        }
    }

    private static List<String> strings(Connection con, String sql, int userId, int parameters)
            throws SQLException {
        List<String> values = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 1; i <= parameters; i++) {
                ps.setInt(i, userId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    values.add(rs.getString(1));
                }
            }
        }
        return values;
    }
}
