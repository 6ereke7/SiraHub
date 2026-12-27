package com.sirahub.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Profile analytics: profile views, post impressions and search appearances.
 * Each is kept as at most one row per person and day (INSERT IGNORE on the
 * primary key), and "today" is the date of the database server.
 */
public class StatsDAO {

    private static final String VIEW =
            "INSERT IGNORE INTO profile_views (profile_id, viewer_id, view_date) VALUES (?, ?, CURRENT_DATE)";

    /** Only posts of someone else. */
    private static final String IMPRESSION =
            "INSERT IGNORE INTO post_impressions (post_id, viewer_id, seen_date)"
            + " SELECT post_id, ?, CURRENT_DATE FROM posts WHERE post_id = ? AND user_id <> ?";

    private static final String APPEARANCE =
            "INSERT IGNORE INTO search_appearances (profile_id, searcher_id, seen_date) VALUES (?, ?, CURRENT_DATE)";

    /** "Last N days" includes today: CURRENT_DATE - (N - 1) and later. */
    private static final String COUNT_VIEWS =
            "SELECT COUNT(*) FROM profile_views WHERE profile_id = ? AND view_date > CURRENT_DATE - INTERVAL ? DAY";

    private static final String COUNT_IMPRESSIONS =
            "SELECT COUNT(*) FROM post_impressions i JOIN posts p ON p.post_id = i.post_id"
            + " WHERE p.user_id = ? AND i.seen_date > CURRENT_DATE - INTERVAL ? DAY";

    private static final String COUNT_APPEARANCES =
            "SELECT COUNT(*) FROM search_appearances WHERE profile_id = ? AND seen_date > CURRENT_DATE - INTERVAL ? DAY";

    private static final String VIEWER_ROLES =
            "SELECT u.role, COUNT(DISTINCT v.viewer_id) FROM profile_views v JOIN users u ON u.user_id = v.viewer_id"
            + " WHERE v.profile_id = ? AND v.view_date > CURRENT_DATE - INTERVAL ? DAY GROUP BY u.role ORDER BY u.role";

    /** Returns true for the viewer's first view of the profile today. */
    public boolean recordView(Connection con, int profileId, int viewerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(VIEW)) {
            ps.setInt(1, profileId);
            ps.setInt(2, viewerId);
            return ps.executeUpdate() == 1;
        }
    }

    public void recordImpressions(Connection con, int viewerId, Collection<Integer> postIds) throws SQLException {
        if (postIds.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = con.prepareStatement(IMPRESSION)) {
            for (int postId : postIds) {
                ps.setInt(1, viewerId);
                ps.setInt(2, postId);
                ps.setInt(3, viewerId);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void recordAppearances(Connection con, int searcherId, Collection<Integer> profileIds) throws SQLException {
        if (profileIds.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = con.prepareStatement(APPEARANCE)) {
            for (int profileId : profileIds) {
                ps.setInt(1, profileId);
                ps.setInt(2, searcherId);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public int countViews(Connection con, int profileId, int days) throws SQLException {
        return count(con, COUNT_VIEWS, profileId, days);
    }

    public int countImpressions(Connection con, int authorId, int days) throws SQLException {
        return count(con, COUNT_IMPRESSIONS, authorId, days);
    }

    public int countAppearances(Connection con, int profileId, int days) throws SQLException {
        return count(con, COUNT_APPEARANCES, profileId, days);
    }

    /** Distinct viewers by role, for example {"Employer": 2, "Job Seeker": 5}. */
    public Map<String, Integer> viewerRoles(Connection con, int profileId, int days) throws SQLException {
        Map<String, Integer> roles = new LinkedHashMap<>();
        try (PreparedStatement ps = con.prepareStatement(VIEWER_ROLES)) {
            ps.setInt(1, profileId);
            ps.setInt(2, days);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    roles.put(rs.getString(1), rs.getInt(2));
                }
            }
        }
        return roles;
    }

    private static int count(Connection con, String sql, int id, int days) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, days);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
