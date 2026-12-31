package com.sirahub.dao;

import com.sirahub.model.NetworkMember;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Members following members (table member_follows). Following is not
 * connecting: it goes one way, needs no answer, and lets the follower see the
 * other member's posts. A member who shares the profile with connections only
 * (Settings > Visibility) can be followed by connections only, and only
 * connections see their posts.
 */
public class MemberFollowDAO {

    /** The member under alias "u" lets everyone follow them. */
    static final String OPEN_TO_FOLLOW =
            " NOT EXISTS (SELECT 1 FROM user_settings us WHERE us.user_id = u.user_id"
            + " AND us.profile_visibility = 'Connections')";

    /** Accepted connection between the reader (?, ?) and u. */
    private static final String CONNECTED_TO_U =
            "EXISTS (SELECT 1 FROM connections c WHERE c.status = 'Accepted'"
            + " AND ((c.requester_id = ? AND c.addressee_id = u.user_id) OR (c.addressee_id = ? AND c.requester_id = u.user_id)))";

    /** Parameters: follower, followee. Only an active member of the network who allows it. */
    private static final String FOLLOW =
            "INSERT IGNORE INTO member_follows (follower_id, followee_id)"
            + " SELECT ?, u.user_id FROM users u WHERE u.user_id = ? AND" + ConnectionDAO.IN_NETWORK;

    private static final String UNFOLLOW = "DELETE FROM member_follows WHERE follower_id = ? AND followee_id = ?";

    /** Parameters: reader, reader, other. */
    private static final String CAN_FOLLOW =
            "SELECT 1 FROM users u WHERE u.user_id = ? AND" + ConnectionDAO.IN_NETWORK
            + " AND (" + OPEN_TO_FOLLOW + " OR " + CONNECTED_TO_U + ")";

    private static final String IS_FOLLOWING =
            "SELECT 1 FROM member_follows WHERE follower_id = ? AND followee_id = ?";

    private static final String COUNT_FOLLOWERS =
            "SELECT COUNT(*) FROM member_follows f JOIN users u ON u.user_id = f.follower_id"
            + " WHERE f.followee_id = ? AND" + ConnectionDAO.IN_NETWORK;

    private static final String COUNT_FOLLOWING =
            "SELECT COUNT(*) FROM member_follows f JOIN users u ON u.user_id = f.followee_id"
            + " WHERE f.follower_id = ? AND" + ConnectionDAO.IN_NETWORK;

    /** Columns of a person in a list, with how the reader relates to them. Parameters: reader x4. */
    private static final String PERSON_COLUMNS =
            ConnectionDAO.MEMBER_COLUMNS + ","
            + " EXISTS (SELECT 1 FROM member_follows mf WHERE mf.follower_id = ? AND mf.followee_id = u.user_id) AS followed,"
            + " (SELECT CASE WHEN c.status = 'Accepted' THEN 'CONNECTED' WHEN c.requester_id = ? THEN 'SENT'"
            + "  ELSE 'RECEIVED' END FROM connections c WHERE (c.requester_id = ? AND c.addressee_id = u.user_id)"
            + "  OR (c.addressee_id = ? AND c.requester_id = u.user_id) LIMIT 1) AS relation,"
            + " " + OPEN_TO_FOLLOW + " AS open_to_follow";

    /** Parameters: reader x4, member, limit. */
    private static final String FOLLOWERS = PERSON_COLUMNS + ConnectionDAO.MEMBER_JOINS
            + " JOIN member_follows f ON f.follower_id = u.user_id"
            + " WHERE f.followee_id = ? AND" + ConnectionDAO.IN_NETWORK + " ORDER BY f.created_at DESC LIMIT ?";

    private static final String FOLLOWING = PERSON_COLUMNS + ConnectionDAO.MEMBER_JOINS
            + " JOIN member_follows f ON f.followee_id = u.user_id"
            + " WHERE f.follower_id = ? AND" + ConnectionDAO.IN_NETWORK + " ORDER BY f.created_at DESC LIMIT ?";

    /**
     * People the reader may know: active members who are not connected with the
     * reader, not asked either way and not followed yet. Members with more
     * connections in common come first, then colleagues of the same company,
     * then the newest. Parameters: reader x4, reader x2 (mutual), reader (company),
     * reader x4 (exclusions), limit.
     */
    private static final String SUGGESTED = PERSON_COLUMNS + ","
            + " (SELECT COUNT(*) FROM connections a WHERE a.status = 'Accepted'"
            + "   AND (a.requester_id = u.user_id OR a.addressee_id = u.user_id)"
            + "   AND EXISTS (SELECT 1 FROM connections b WHERE b.status = 'Accepted'"
            + "   AND ((b.requester_id = ? AND b.addressee_id = IF(a.requester_id = u.user_id, a.addressee_id, a.requester_id))"
            + "   OR (b.addressee_id = ? AND b.requester_id = IF(a.requester_id = u.user_id, a.addressee_id, a.requester_id)))))"
            + "   AS mutual,"
            + " u.company_id IS NOT NULL AND u.company_id = (SELECT me.company_id FROM users me WHERE me.user_id = ?)"
            + "   AS colleague"
            + ConnectionDAO.MEMBER_JOINS
            + " WHERE" + ConnectionDAO.IN_NETWORK + " AND u.user_id <> ?"
            + " AND NOT EXISTS (SELECT 1 FROM connections x WHERE (x.requester_id = ? AND x.addressee_id = u.user_id)"
            + "   OR (x.addressee_id = ? AND x.requester_id = u.user_id))"
            + " AND NOT EXISTS (SELECT 1 FROM member_follows y WHERE y.follower_id = ? AND y.followee_id = u.user_id)"
            + " ORDER BY mutual DESC, colleague DESC, u.created_at DESC, u.user_id DESC LIMIT ?";

    /** How the reader relates to each of these members. Parameters: reader x3, then the ids. */
    private static final String STATES =
            "SELECT u.user_id,"
            + " EXISTS (SELECT 1 FROM member_follows mf WHERE mf.follower_id = ? AND mf.followee_id = u.user_id) AS followed,"
            + " " + CONNECTED_TO_U + " AS connected, " + OPEN_TO_FOLLOW + " AS open_to_follow"
            + " FROM users u WHERE u.user_id IN (%s)";

    /** How the reader relates to one member, for a follow button. */
    public record State(boolean followed, boolean connected, boolean openToFollow) {
        public boolean canFollow() {
            return connected || openToFollow;
        }
    }

    /** Returns true if a new follow was saved; false if it already existed or is not allowed. */
    public boolean follow(Connection con, int followerId, int followeeId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FOLLOW)) {
            ps.setInt(1, followerId);
            ps.setInt(2, followeeId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean unfollow(Connection con, int followerId, int followeeId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UNFOLLOW)) {
            ps.setInt(1, followerId);
            ps.setInt(2, followeeId);
            return ps.executeUpdate() == 1;
        }
    }

    /** The other member is active in the network and lets the reader follow them. */
    public boolean canFollow(Connection con, int readerId, int otherId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CAN_FOLLOW)) {
            ps.setInt(1, otherId);
            ps.setInt(2, readerId);
            ps.setInt(3, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isFollowing(Connection con, int followerId, int followeeId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(IS_FOLLOWING)) {
            ps.setInt(1, followerId);
            ps.setInt(2, followeeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int countFollowers(Connection con, int userId) throws SQLException {
        return count(con, COUNT_FOLLOWERS, userId);
    }

    public int countFollowing(Connection con, int userId) throws SQLException {
        return count(con, COUNT_FOLLOWING, userId);
    }

    public List<NetworkMember> findFollowers(Connection con, int readerId, int memberId, int limit) throws SQLException {
        return people(con, FOLLOWERS, readerId, memberId, limit);
    }

    public List<NetworkMember> findFollowing(Connection con, int readerId, int memberId, int limit) throws SQLException {
        return people(con, FOLLOWING, readerId, memberId, limit);
    }

    public List<NetworkMember> findSuggested(Connection con, int readerId, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SUGGESTED)) {
            int i = setReader(ps, 1, readerId);
            ps.setInt(i++, readerId);
            ps.setInt(i++, readerId);
            ps.setInt(i++, readerId);
            for (int k = 0; k < 4; k++) {
                ps.setInt(i++, readerId);
            }
            ps.setInt(i, limit);
            List<NetworkMember> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NetworkMember m = person(rs);
                    m.setMutual(rs.getInt("mutual"));
                    list.add(m);
                }
            }
            return list;
        }
    }

    /** How the reader relates to each of these members, by id. */
    public Map<Integer, State> states(Connection con, int readerId, Collection<Integer> ids) throws SQLException {
        if (ids.isEmpty()) {
            return Map.of();
        }
        String sql = String.format(STATES, String.join(",", Collections.nCopies(ids.size(), "?")));
        Map<Integer, State> states = new HashMap<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, readerId);
            ps.setInt(2, readerId);
            ps.setInt(3, readerId);
            int i = 4;
            for (int id : ids) {
                ps.setInt(i++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    states.put(rs.getInt("user_id"), new State(rs.getBoolean("followed"),
                            rs.getBoolean("connected"), rs.getBoolean("open_to_follow")));
                }
            }
        }
        return states;
    }

    private static int count(Connection con, String sql, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static List<NetworkMember> people(Connection con, String sql, int readerId, int memberId, int limit)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            int i = setReader(ps, 1, readerId);
            ps.setInt(i++, memberId);
            ps.setInt(i, limit);
            List<NetworkMember> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(person(rs));
                }
            }
            return list;
        }
    }

    /** Sets the four reader parameters of PERSON_COLUMNS; returns the next index. */
    private static int setReader(PreparedStatement ps, int first, int readerId) throws SQLException {
        for (int k = 0; k < 4; k++) {
            ps.setInt(first + k, readerId);
        }
        return first + 4;
    }

    private static NetworkMember person(ResultSet rs) throws SQLException {
        NetworkMember m = ConnectionDAO.mapMember(rs);
        m.setFollowed(rs.getBoolean("followed"));
        String relation = rs.getString("relation");
        if (relation != null) {
            m.setState(NetworkMember.State.valueOf(relation));
        }
        m.setOpenToFollow(rs.getBoolean("open_to_follow"));
        return m;
    }

    /**
     * Members the author knows, whom a post or comment of the author may
     * mention: connections, followers, members the author follows, and members
     * of the author's groups. Parameters: author x6.
     */
    private static final String MENTIONABLE =
            ConnectionDAO.MEMBER_COLUMNS + ConnectionDAO.MEMBER_JOINS
            + " WHERE" + ConnectionDAO.IN_NETWORK + " AND u.user_id <> ? AND ("
            + " EXISTS (SELECT 1 FROM connections c WHERE c.status = 'Accepted'"
            + "   AND ((c.requester_id = ? AND c.addressee_id = u.user_id) OR (c.addressee_id = ? AND c.requester_id = u.user_id)))"
            + " OR EXISTS (SELECT 1 FROM member_follows f WHERE (f.follower_id = ? AND f.followee_id = u.user_id)"
            + "   OR (f.followee_id = ? AND f.follower_id = u.user_id))"
            + " OR EXISTS (SELECT 1 FROM group_members a JOIN group_members b ON b.group_id = a.group_id"
            + "   WHERE a.user_id = ? AND a.status = 'Member' AND b.user_id = u.user_id AND b.status = 'Member'))"
            + " LIMIT 2000";

    public List<NetworkMember> findMentionable(Connection con, int authorId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MENTIONABLE)) {
            for (int i = 1; i <= 6; i++) {
                ps.setInt(i, authorId);
            }
            List<NetworkMember> list = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(ConnectionDAO.mapMember(rs));
                }
            }
            return list;
        }
    }

    /**
     * Who sees the member's news: active connections, and active followers if the
     * member lets everyone follow them. Parameters: member x5.
     */
    private static final String AUDIENCE =
            "SELECT u.user_id FROM users u WHERE" + ConnectionDAO.IN_NETWORK + " AND u.user_id <> ? AND ("
            + " EXISTS (SELECT 1 FROM connections c WHERE c.status = 'Accepted'"
            + "   AND ((c.requester_id = ? AND c.addressee_id = u.user_id) OR (c.addressee_id = ? AND c.requester_id = u.user_id)))"
            + " OR (EXISTS (SELECT 1 FROM member_follows f WHERE f.followee_id = ? AND f.follower_id = u.user_id)"
            + "   AND NOT EXISTS (SELECT 1 FROM user_settings us WHERE us.user_id = ? AND us.profile_visibility = 'Connections')))"
            + " LIMIT 5000";

    public List<Integer> findAudience(Connection con, int memberId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(AUDIENCE)) {
            for (int i = 1; i <= 5; i++) {
                ps.setInt(i, memberId);
            }
            List<Integer> ids = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
            return ids;
        }
    }
}
