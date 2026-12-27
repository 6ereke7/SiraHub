package com.sirahub.dao;

import com.sirahub.model.NetworkMember;
import com.sirahub.model.Role;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Connections between members (Phase 2 of the expansion). One row per pair:
 * Pending while the request waits, Accepted once the other member agrees.
 * A declined or withdrawn request, and a removed connection, is deleted.
 *
 * Only active Job Seekers, Employers and HR Managers take part. Admins and
 * accounts that are not active never appear, in either direction.
 */
public class ConnectionDAO {

    /** The members who can use the network, as an SQL condition on "u". */
    static final String IN_NETWORK =
            " u.account_status = 'Active' AND u.hibernated_at IS NULL"
            + " AND u.role IN ('Job Seeker', 'Employer', 'HR Manager')";

    static final String MEMBER_COLUMNS =
            "SELECT u.user_id, u.full_name, u.role, sp.headline, co.company_name,"
            + " sp.photo_path IS NOT NULL AS has_photo";

    static final String MEMBER_JOINS =
            " FROM users u"
            + " LEFT JOIN seeker_profiles sp ON sp.user_id = u.user_id"
            + " LEFT JOIN companies co ON co.company_id = u.company_id";

    private static final String FIND_MEMBER =
            MEMBER_COLUMNS + MEMBER_JOINS + " WHERE u.user_id = ? AND" + IN_NETWORK;

    private static final String SEARCH =
            MEMBER_COLUMNS + ", c.status, c.requester_id, 0 AS minutes_ago" + MEMBER_JOINS
            + " LEFT JOIN connections c ON (c.requester_id = ? AND c.addressee_id = u.user_id)"
            + " OR (c.addressee_id = ? AND c.requester_id = u.user_id)"
            + " WHERE" + IN_NETWORK + " AND u.user_id <> ?"
            + " AND (u.full_name LIKE ? ESCAPE '!' OR sp.headline LIKE ? ESCAPE '!' OR co.company_name LIKE ? ESCAPE '!')"
            + " ORDER BY u.full_name, u.user_id LIMIT ?";

    private static final String RECEIVED =
            MEMBER_COLUMNS + ", c.status, c.requester_id,"
            + " TIMESTAMPDIFF(MINUTE, c.created_at, NOW()) AS minutes_ago" + MEMBER_JOINS
            + " JOIN connections c ON c.requester_id = u.user_id"
            + " WHERE c.addressee_id = ? AND c.status = 'Pending' AND" + IN_NETWORK
            + " ORDER BY c.created_at DESC, c.connection_id DESC LIMIT ?";

    private static final String SENT =
            MEMBER_COLUMNS + ", c.status, c.requester_id,"
            + " TIMESTAMPDIFF(MINUTE, c.created_at, NOW()) AS minutes_ago" + MEMBER_JOINS
            + " JOIN connections c ON c.addressee_id = u.user_id"
            + " WHERE c.requester_id = ? AND c.status = 'Pending' AND" + IN_NETWORK
            + " ORDER BY c.created_at DESC, c.connection_id DESC LIMIT ?";

    private static final String CONNECTED =
            MEMBER_COLUMNS + ", c.status, c.requester_id,"
            + " TIMESTAMPDIFF(MINUTE, c.accepted_at, NOW()) AS minutes_ago" + MEMBER_JOINS
            + " JOIN connections c ON (c.requester_id = ? AND c.addressee_id = u.user_id)"
            + " OR (c.addressee_id = ? AND c.requester_id = u.user_id)"
            + " WHERE c.status = 'Accepted' AND" + IN_NETWORK
            + " ORDER BY u.full_name, u.user_id LIMIT ?";

    private static final String COUNT_CONNECTED =
            "SELECT COUNT(*) FROM connections c JOIN users u"
            + " ON u.user_id = IF(c.requester_id = ?, c.addressee_id, c.requester_id)"
            + " WHERE (c.requester_id = ? OR c.addressee_id = ?) AND c.status = 'Accepted' AND" + IN_NETWORK;

    private static final String COUNT_SENT =
            "SELECT COUNT(*) FROM connections WHERE requester_id = ? AND status = 'Pending'";

    /** The row of a pair, locked until the transaction ends. Columns: requester, status. */
    private static final String LOCK_PAIR =
            "SELECT requester_id, status FROM connections"
            + " WHERE (requester_id = ? AND addressee_id = ?) OR (requester_id = ? AND addressee_id = ?) FOR UPDATE";

    private static final String INSERT =
            "INSERT INTO connections (requester_id, addressee_id) VALUES (?, ?)";

    private static final String ACCEPT =
            "UPDATE connections SET status = 'Accepted', accepted_at = NOW()"
            + " WHERE requester_id = ? AND addressee_id = ? AND status = 'Pending'";

    private static final String DELETE_PENDING =
            "DELETE FROM connections WHERE requester_id = ? AND addressee_id = ? AND status = 'Pending'";

    private static final String DELETE_ACCEPTED =
            "DELETE FROM connections WHERE status = 'Accepted'"
            + " AND ((requester_id = ? AND addressee_id = ?) OR (requester_id = ? AND addressee_id = ?))";

    private static final String ARE_CONNECTED =
            "SELECT 1 FROM connections WHERE status = 'Accepted'"
            + " AND ((requester_id = ? AND addressee_id = ?) OR (requester_id = ? AND addressee_id = ?))";

    /**
     * Connections who changed their professional profile in the last days: the
     * profile itself (not just created with the account), an education or
     * experience entry, or a new link. Newest change first.
     */
    private static final String RECENTLY_CHANGED =
            MEMBER_COLUMNS + ", TIMESTAMPDIFF(MINUTE, x.changed, NOW()) AS minutes_ago" + MEMBER_JOINS
            + " JOIN (SELECT user_id, MAX(changed) AS changed FROM ("
            + " SELECT p.user_id, p.updated_at AS changed FROM seeker_profiles p JOIN users a ON a.user_id = p.user_id"
            + " WHERE p.updated_at > a.created_at + INTERVAL 1 MINUTE"
            + " UNION ALL SELECT user_id, updated_at FROM profile_experience"
            + " UNION ALL SELECT user_id, updated_at FROM profile_education"
            + " UNION ALL SELECT user_id, created_at FROM profile_links) changes GROUP BY user_id) x"
            + " ON x.user_id = u.user_id"
            + " JOIN connections c ON c.status = 'Accepted'"
            + " AND ((c.requester_id = ? AND c.addressee_id = u.user_id) OR (c.addressee_id = ? AND c.requester_id = u.user_id))"
            + " WHERE" + IN_NETWORK + " AND x.changed > NOW() - INTERVAL ? DAY"
            + " ORDER BY x.changed DESC, u.user_id LIMIT ?";

    public List<NetworkMember> findRecentlyChanged(Connection con, int readerId, int days, int limit)
            throws SQLException {
        List<NetworkMember> members = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(RECENTLY_CHANGED)) {
            ps.setInt(1, readerId);
            ps.setInt(2, readerId);
            ps.setInt(3, days);
            ps.setInt(4, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NetworkMember m = mapMember(rs);
                    m.setState(NetworkMember.State.CONNECTED);
                    m.setMinutesAgo(Math.max(0, rs.getLong("minutes_ago")));
                    members.add(m);
                }
            }
        }
        return members;
    }

    /** An active member of the network, or null (unknown, Admin, inactive or blocked). */
    public NetworkMember findMember(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_MEMBER)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapMember(rs) : null;
            }
        }
    }

    /** Members whose name, headline or company contains the text, with how they relate to the reader. */
    public List<NetworkMember> search(Connection con, int readerId, String text, int limit) throws SQLException {
        String pattern = contains(text);
        try (PreparedStatement ps = con.prepareStatement(SEARCH)) {
            ps.setInt(1, readerId);
            ps.setInt(2, readerId);
            ps.setInt(3, readerId);
            ps.setString(4, pattern);
            ps.setString(5, pattern);
            ps.setString(6, pattern);
            ps.setInt(7, limit);
            return list(ps, readerId);
        }
    }

    /** Requests that wait for the reader's answer, newest first. */
    public List<NetworkMember> findReceived(Connection con, int readerId, int limit) throws SQLException {
        return listFor(con, RECEIVED, readerId, limit);
    }

    /** Requests the reader sent that still wait, newest first. */
    public List<NetworkMember> findSent(Connection con, int readerId, int limit) throws SQLException {
        return listFor(con, SENT, readerId, limit);
    }

    /** The reader's connections, by name. */
    public List<NetworkMember> findConnected(Connection con, int readerId, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CONNECTED)) {
            ps.setInt(1, readerId);
            ps.setInt(2, readerId);
            ps.setInt(3, limit);
            return list(ps, readerId);
        }
    }

    public int countConnected(Connection con, int readerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT_CONNECTED)) {
            ps.setInt(1, readerId);
            ps.setInt(2, readerId);
            ps.setInt(3, readerId);
            return single(ps);
        }
    }

    public int countSent(Connection con, int readerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT_SENT)) {
            ps.setInt(1, readerId);
            return single(ps);
        }
    }

    /** How the pair is connected now, seen from "me". Locks the row, if there is one. */
    public NetworkMember.State lockPair(Connection con, int me, int other) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LOCK_PAIR)) {
            ps.setInt(1, me);
            ps.setInt(2, other);
            ps.setInt(3, other);
            ps.setInt(4, me);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? state(rs.getString(2), rs.getInt(1), me) : NetworkMember.State.NONE;
            }
        }
    }

    public void insert(Connection con, int requesterId, int addresseeId) throws SQLException {
        update(con, INSERT, requesterId, addresseeId);
    }

    /** Accepts the request that "requester" sent to "addressee". False if there is none. */
    public boolean accept(Connection con, int requesterId, int addresseeId) throws SQLException {
        return update(con, ACCEPT, requesterId, addresseeId) == 1;
    }

    /** Deletes a waiting request (declined or withdrawn). False if there is none. */
    public boolean deletePending(Connection con, int requesterId, int addresseeId) throws SQLException {
        return update(con, DELETE_PENDING, requesterId, addresseeId) == 1;
    }

    /** Ends a connection, whoever asked first. False if the two are not connected. */
    public boolean deleteAccepted(Connection con, int me, int other) throws SQLException {
        return update(con, DELETE_ACCEPTED, me, other, other, me) == 1;
    }

    public boolean areConnected(Connection con, int me, int other) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(ARE_CONNECTED)) {
            ps.setInt(1, me);
            ps.setInt(2, other);
            ps.setInt(3, other);
            ps.setInt(4, me);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static List<NetworkMember> listFor(Connection con, String sql, int readerId, int limit)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, readerId);
            ps.setInt(2, limit);
            return list(ps, readerId);
        }
    }

    private static List<NetworkMember> list(PreparedStatement ps, int readerId) throws SQLException {
        List<NetworkMember> members = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                NetworkMember m = mapMember(rs);
                m.setState(state(rs.getString("status"), rs.getInt("requester_id"), readerId));
                m.setMinutesAgo(Math.max(0, rs.getLong("minutes_ago")));
                members.add(m);
            }
        }
        return members;
    }

    /** Shared with MessageDAO, which shows the same public details. */
    static NetworkMember mapMember(ResultSet rs) throws SQLException {
        NetworkMember m = new NetworkMember();
        m.setUserId(rs.getInt("user_id"));
        m.setFullName(rs.getString("full_name"));
        m.setRole(Role.fromDbValue(rs.getString("role")));
        m.setHeadline(rs.getString("headline"));
        m.setCompanyName(rs.getString("company_name"));
        m.setPhoto(rs.getBoolean("has_photo"));
        return m;
    }

    private static NetworkMember.State state(String status, int requesterId, int readerId) {
        if (status == null) {
            return NetworkMember.State.NONE;
        }
        if ("Accepted".equals(status)) {
            return NetworkMember.State.CONNECTED;
        }
        return requesterId == readerId ? NetworkMember.State.SENT : NetworkMember.State.RECEIVED;
    }

    private static int update(Connection con, String sql, int... values) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                ps.setInt(i + 1, values[i]);
            }
            return ps.executeUpdate();
        }
    }

    private static int single(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** LIKE pattern for "contains", where % and _ typed by the member are plain characters. */
    private static String contains(String text) {
        return "%" + text.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
}
