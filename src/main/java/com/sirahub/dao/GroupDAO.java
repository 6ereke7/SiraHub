package com.sirahub.dao;

import com.sirahub.model.Group;
import com.sirahub.model.NetworkMember;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Groups and their members (tables member_groups and group_members). Only
 * active members of the network count and appear; a group whose owner is no
 * longer active is not shown.
 */
public class GroupDAO {

    /** The member under alias "m" (a user) is an active member of the network. */
    private static final String MEMBER_ACTIVE =
            " m.account_status = 'Active' AND m.hibernated_at IS NULL AND m.role IN ('Job Seeker', 'Employer', 'HR Manager')";

    /** Parameter: reader. */
    private static final String COLUMNS =
            "SELECT g.group_id, g.name, g.description, g.rules, g.privacy, g.owner_id, o.full_name AS owner_name,"
            + " TIMESTAMPDIFF(MINUTE, g.created_at, NOW()) AS minutes_ago,"
            + " (SELECT COUNT(*) FROM group_members gm JOIN users m ON m.user_id = gm.user_id"
            + "  WHERE gm.group_id = g.group_id AND gm.status = 'Member' AND" + MEMBER_ACTIVE + ") AS members,"
            + " (SELECT COUNT(*) FROM group_members gm JOIN users m ON m.user_id = gm.user_id"
            + "  WHERE gm.group_id = g.group_id AND gm.status = 'Requested' AND" + MEMBER_ACTIVE + ") AS requests,"
            + " me.role AS my_role, me.status AS my_status"
            + " FROM member_groups g JOIN users o ON o.user_id = g.owner_id"
            + " LEFT JOIN group_members me ON me.group_id = g.group_id AND me.user_id = ?"
            + " WHERE o.account_status = 'Active' AND o.hibernated_at IS NULL";

    private static final String ONE = COLUMNS + " AND g.group_id = ?";

    private static final String MINE = COLUMNS + " AND me.status = ? ORDER BY g.name, g.group_id LIMIT ?";

    /** Groups the reader has no part in, by name or description. Parameters: reader, text x2, limit. */
    private static final String DISCOVER = "SELECT * FROM (" + COLUMNS + " AND me.user_id IS NULL"
            + " AND (? = '' OR g.name LIKE ? ESCAPE '!' OR g.description LIKE ? ESCAPE '!')) d"
            + " ORDER BY d.members DESC, d.name, d.group_id LIMIT ?";

    private static final String INSERT =
            "INSERT INTO member_groups (owner_id, name, description, rules, privacy) VALUES (?, ?, ?, ?, ?)";

    private static final String UPDATE =
            "UPDATE member_groups SET name = ?, description = ?, rules = ?, privacy = ? WHERE group_id = ?";

    private static final String DELETE = "DELETE FROM member_groups WHERE group_id = ?";

    private static final String JOIN =
            "INSERT IGNORE INTO group_members (group_id, user_id, role, status, joined_at) VALUES (?, ?, ?, ?, ?)";

    private static final String LOCK_MEMBERSHIP =
            "SELECT role, status FROM group_members WHERE group_id = ? AND user_id = ? FOR UPDATE";

    private static final String ACCEPT =
            "UPDATE group_members SET status = 'Member', joined_at = NOW() WHERE group_id = ? AND user_id = ?"
            + " AND status = 'Requested'";

    private static final String REMOVE =
            "DELETE FROM group_members WHERE group_id = ? AND user_id = ? AND role <> 'Owner'";

    private static final String SET_ROLE =
            "UPDATE group_members SET role = ? WHERE group_id = ? AND user_id = ? AND status = 'Member'";

    private static final String SET_OWNER = "UPDATE member_groups SET owner_id = ? WHERE group_id = ?";

    /** Parameters: group, status, limit. Owner first, then admins, then by name. */
    private static final String PEOPLE =
            ConnectionDAO.MEMBER_COLUMNS + ", gm.role AS group_role,"
            + " TIMESTAMPDIFF(MINUTE, IFNULL(gm.joined_at, gm.requested_at), NOW()) AS minutes_ago"
            + ConnectionDAO.MEMBER_JOINS + " JOIN group_members gm ON gm.user_id = u.user_id"
            + " WHERE gm.group_id = ? AND gm.status = ? AND" + ConnectionDAO.IN_NETWORK
            + " ORDER BY FIELD(gm.role, 'Owner', 'Admin', 'Member'), u.full_name, u.user_id LIMIT ?";

    /** Owners and admins, who hear about requests. */
    private static final String MANAGERS =
            "SELECT gm.user_id FROM group_members gm JOIN users m ON m.user_id = gm.user_id"
            + " WHERE gm.group_id = ? AND gm.status = 'Member' AND gm.role IN ('Owner', 'Admin') AND" + MEMBER_ACTIVE;

    private static final String MEMBER_IDS =
            "SELECT gm.user_id FROM group_members gm JOIN users m ON m.user_id = gm.user_id"
            + " WHERE gm.group_id = ? AND gm.status = 'Member' AND gm.user_id <> ? AND" + MEMBER_ACTIVE + " LIMIT ?";

    private static final String COUNT_OWNED = "SELECT COUNT(*) FROM member_groups WHERE owner_id = ?";

    /** A member's place in a group. */
    public record Membership(String role, String status) {
        public boolean isMember() {
            return "Member".equals(status);
        }

        public boolean isManager() {
            return isMember() && ("Owner".equals(role) || "Admin".equals(role));
        }

        public boolean isOwner() {
            return isMember() && "Owner".equals(role);
        }
    }

    public int insert(Connection con, int ownerId, String name, String description, String rules, String privacy)
            throws SQLException {
        int id;
        try (PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, ownerId);
            ps.setString(2, name);
            ps.setString(3, description);
            setText(ps, 4, rules);
            ps.setString(5, privacy);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                id = keys.getInt(1);
            }
        }
        join(con, id, ownerId, "Owner", "Member");
        return id;
    }

    public boolean update(Connection con, int groupId, String name, String description, String rules, String privacy)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE)) {
            ps.setString(1, name);
            ps.setString(2, description);
            setText(ps, 3, rules);
            ps.setString(4, privacy);
            ps.setInt(5, groupId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Deletes the group with its members, requests and posts. */
    public void delete(Connection con, int groupId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setInt(1, groupId);
            ps.executeUpdate();
        }
    }

    public Group findOne(Connection con, int readerId, int groupId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(ONE)) {
            ps.setInt(1, readerId);
            ps.setInt(2, groupId);
            List<Group> groups = list(ps);
            return groups.isEmpty() ? null : groups.get(0);
        }
    }

    /** The groups the reader belongs to ("Member") or asked to join ("Requested"). */
    public List<Group> findMine(Connection con, int readerId, String status, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MINE)) {
            ps.setInt(1, readerId);
            ps.setString(2, status);
            ps.setInt(3, limit);
            return list(ps);
        }
    }

    public List<Group> discover(Connection con, int readerId, String text, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DISCOVER)) {
            String like = "%" + text.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            ps.setInt(1, readerId);
            ps.setString(2, text);
            ps.setString(3, like);
            ps.setString(4, like);
            ps.setInt(5, limit);
            return list(ps);
        }
    }

    /** Returns false if the member already has a place in the group. */
    public boolean join(Connection con, int groupId, int userId, String role, String status) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(JOIN)) {
            ps.setInt(1, groupId);
            ps.setInt(2, userId);
            ps.setString(3, role);
            ps.setString(4, status);
            if ("Member".equals(status)) {
                ps.setTimestamp(5, new java.sql.Timestamp(System.currentTimeMillis()));
            } else {
                ps.setNull(5, Types.TIMESTAMP);
            }
            return ps.executeUpdate() == 1;
        }
    }

    /** The member's place in the group, locked until the transaction ends; null if none. */
    public Membership lockMembership(Connection con, int groupId, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LOCK_MEMBERSHIP)) {
            ps.setInt(1, groupId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Membership(rs.getString("role"), rs.getString("status")) : null;
            }
        }
    }

    public boolean accept(Connection con, int groupId, int userId) throws SQLException {
        return change(con, ACCEPT, groupId, userId);
    }

    /** Removes a member or a request; never the owner. */
    public boolean remove(Connection con, int groupId, int userId) throws SQLException {
        return change(con, REMOVE, groupId, userId);
    }

    public boolean setRole(Connection con, int groupId, int userId, String role) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SET_ROLE)) {
            ps.setString(1, role);
            ps.setInt(2, groupId);
            ps.setInt(3, userId);
            return ps.executeUpdate() == 1;
        }
    }

    public void setOwner(Connection con, int groupId, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SET_OWNER)) {
            ps.setInt(1, userId);
            ps.setInt(2, groupId);
            ps.executeUpdate();
        }
    }

    /** Members ("Member") or requests ("Requested") of a group; each person's role is in their state name. */
    public List<GroupPerson> findPeople(Connection con, int groupId, String status, int limit) throws SQLException {
        List<GroupPerson> people = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(PEOPLE)) {
            ps.setInt(1, groupId);
            ps.setString(2, status);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NetworkMember m = ConnectionDAO.mapMember(rs);
                    m.setMinutesAgo(Math.max(0, rs.getLong("minutes_ago")));
                    people.add(new GroupPerson(m, rs.getString("group_role")));
                }
            }
        }
        return people;
    }

    /** One person of a group's member list, with their role in the group. */
    public record GroupPerson(NetworkMember member, String role) {
    }

    public List<Integer> findManagers(Connection con, int groupId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MANAGERS)) {
            ps.setInt(1, groupId);
            return ids(ps);
        }
    }

    /** The other members, who hear about a new post. */
    public List<Integer> findMemberIds(Connection con, int groupId, int exceptId, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MEMBER_IDS)) {
            ps.setInt(1, groupId);
            ps.setInt(2, exceptId);
            ps.setInt(3, limit);
            return ids(ps);
        }
    }

    public int countOwned(Connection con, int ownerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT_OWNED)) {
            ps.setInt(1, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static List<Integer> ids(PreparedStatement ps) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getInt(1));
            }
        }
        return ids;
    }

    private static boolean change(Connection con, String sql, int groupId, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, groupId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    private static void setText(PreparedStatement ps, int index, String text) throws SQLException {
        if (text == null || text.isEmpty()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, text);
        }
    }

    private static List<Group> list(PreparedStatement ps) throws SQLException {
        List<Group> groups = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Group g = new Group();
                g.setGroupId(rs.getInt("group_id"));
                g.setName(rs.getString("name"));
                g.setDescription(rs.getString("description"));
                g.setRules(rs.getString("rules"));
                g.setPrivacy(rs.getString("privacy"));
                g.setOwnerId(rs.getInt("owner_id"));
                g.setOwnerName(rs.getString("owner_name"));
                g.setMembers(rs.getInt("members"));
                g.setMyRole(rs.getString("my_role"));
                g.setMyStatus(rs.getString("my_status"));
                g.setRequests(g.isManager() ? rs.getInt("requests") : 0);
                g.setMinutesAgo(Math.max(0, rs.getLong("minutes_ago")));
                groups.add(g);
            }
        }
        return groups;
    }
}
