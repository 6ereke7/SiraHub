package com.sirahub.dao;

import com.sirahub.model.Role;
import com.sirahub.util.DeviceLabel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Table account_events: sign-ins and account changes of every member, which
 * the Admin reads in the account activity log (FR-44). Rows are only added.
 * Passwords, codes and tokens are never stored.
 */
public class AccountEventDAO {

    /** The kinds of event, in the order of the Admin's filter. */
    public static final List<String> EVENTS = List.of("registered", "activated", "login", "login.remembered",
            "login.failed", "twostep.failed", "logout", "password.changed", "password.reset", "email.changed",
            "twostep.on", "twostep.off", "device.signout", "account.hibernated", "account.closed");

    private static final String INSERT =
            "INSERT INTO account_events (user_id, event, ip_address, user_agent) VALUES (?, ?, ?, ?)";

    private static final String FROM =
            " FROM account_events e JOIN users u ON u.user_id = e.user_id"
            + " WHERE (u.full_name LIKE ? OR u.email LIKE ?)";

    private static final String COLUMNS =
            "SELECT e.event_id, e.user_id, u.full_name, u.email, u.role, e.event, e.ip_address, e.user_agent,"
            + " e.created_at";

    /** Adds one event. Unknown kinds are refused, so the log only holds what the filter can show. */
    public void insert(Connection con, int userId, String event, String ip, String userAgent) throws SQLException {
        if (!EVENTS.contains(event)) {
            throw new IllegalArgumentException("Unknown account event: " + event);
        }
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            ps.setInt(1, userId);
            ps.setString(2, event);
            ps.setString(3, ip == null ? null : cut(ip, 45));
            ps.setString(4, userAgent == null ? null : cut(userAgent, 255));
            ps.executeUpdate();
        }
    }

    /**
     * One page of the log, newest first: by part of the member's name or email,
     * one kind of event (null: all) and one member (0: everyone).
     */
    public AdminDAO.Page<Event> find(Connection con, String query, String event, int userId, int page)
            throws SQLException {
        List<Object> values = new ArrayList<>(List.of(AdminDAO.like(query), AdminDAO.like(query)));
        StringBuilder where = new StringBuilder();
        if (event != null) {
            where.append(" AND e.event = ?");
            values.add(event);
        }
        if (userId > 0) {
            where.append(" AND e.user_id = ?");
            values.add(userId);
        }
        int total;
        try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*)" + FROM + where)) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                total = rs.getInt(1);
            }
        }
        AdminDAO.Page<Event> result = new AdminDAO.Page<>(total, page);
        values.add(AdminDAO.PAGE_SIZE);
        values.add(result.offset());
        try (PreparedStatement ps = con.prepareStatement(COLUMNS + FROM + where
                + " ORDER BY e.created_at DESC, e.event_id DESC LIMIT ? OFFSET ?")) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.getItems().add(event(rs));
                }
            }
        }
        return result;
    }

    private static Event event(ResultSet rs) throws SQLException {
        Event e = new Event();
        e.eventId = rs.getInt("event_id");
        e.userId = rs.getInt("user_id");
        e.fullName = rs.getString("full_name");
        e.email = rs.getString("email");
        e.role = Role.fromDbValue(rs.getString("role"));
        e.event = rs.getString("event");
        e.ip = rs.getString("ip_address");
        String agent = rs.getString("user_agent");
        e.device = agent == null ? null : DeviceLabel.browser(agent) + ", " + DeviceLabel.system(agent);
        Timestamp at = rs.getTimestamp("created_at");
        e.at = at == null ? null : at.toLocalDateTime();
        return e;
    }

    private static void bind(PreparedStatement ps, List<Object> values) throws SQLException {
        for (int i = 0; i < values.size(); i++) {
            ps.setObject(i + 1, values.get(i));
        }
    }

    private static String cut(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    /** One row of the log. */
    public static class Event {
        private int eventId;
        private int userId;
        private String fullName;
        private String email;
        private Role role;
        private String event;
        private String ip;
        private String device;
        private LocalDateTime at;

        public int getEventId() { return eventId; }
        public int getUserId() { return userId; }
        public String getFullName() { return fullName; }
        public String getEmail() { return email; }
        public Role getRole() { return role; }
        public String getEvent() { return event; }
        public String getIp() { return ip; }
        public String getDevice() { return device; }
        public LocalDateTime getAt() { return at; }
    }
}
