package com.sirahub.dao;

import com.sirahub.model.Event;
import com.sirahub.model.NetworkMember;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Events and who responds to them (tables events and event_attendees). Every
 * member of the network sees the events of active organisers; only active
 * members count as interested or attending.
 */
public class EventDAO {

    /** An attendee under alias "a" is an active member of the network. */
    private static final String ATTENDEE_ACTIVE =
            " a.account_status = 'Active' AND a.hibernated_at IS NULL AND a.role IN ('Job Seeker', 'Employer', 'HR Manager')";

    /** Parameters: reader x3 (response, connections attending). Organizer is "u". */
    private static final String COLUMNS =
            ConnectionDAO.MEMBER_COLUMNS + ", e.event_id, e.title, e.description, e.format, e.location, e.online_link,"
            + " e.starts_at, e.ends_at, e.banner_path IS NOT NULL AS has_banner, e.cancelled_at IS NOT NULL AS cancelled,"
            + " (SELECT COUNT(*) FROM event_attendees ea JOIN users a ON a.user_id = ea.user_id"
            + "  WHERE ea.event_id = e.event_id AND ea.response = 'Interested' AND" + ATTENDEE_ACTIVE + ") AS interested,"
            + " (SELECT COUNT(*) FROM event_attendees ea JOIN users a ON a.user_id = ea.user_id"
            + "  WHERE ea.event_id = e.event_id AND ea.response = 'Attending' AND" + ATTENDEE_ACTIVE + ") AS attending,"
            + " (SELECT ea.response FROM event_attendees ea WHERE ea.event_id = e.event_id AND ea.user_id = ?) AS my_response,"
            + " (SELECT COUNT(*) FROM event_attendees ea JOIN connections c ON c.status = 'Accepted'"
            + "  AND ((c.requester_id = ? AND c.addressee_id = ea.user_id) OR (c.addressee_id = ? AND c.requester_id = ea.user_id))"
            + "  JOIN users a ON a.user_id = ea.user_id"
            + "  WHERE ea.event_id = e.event_id AND ea.response = 'Attending' AND" + ATTENDEE_ACTIVE + ") AS connections_going"
            + ConnectionDAO.MEMBER_JOINS + " JOIN events e ON e.organizer_id = u.user_id"
            + " WHERE" + ConnectionDAO.IN_NETWORK;

    /** Not over yet and not cancelled. */
    private static final String UPCOMING_ONLY =
            " AND e.cancelled_at IS NULL AND IFNULL(e.ends_at, e.starts_at) >= NOW()";

    private static final String ONE = COLUMNS + " AND e.event_id = ?";

    /**
     * Upcoming events of others that the reader has not answered, organised by
     * a connection or a followed member, or attended by connections; those with
     * more connections attending first, then the soonest. Parameters: reader x3,
     * reader, reader x3, limit.
     */
    private static final String RECOMMENDED = "SELECT * FROM (" + COLUMNS + UPCOMING_ONLY
            + " AND e.organizer_id <> ?"
            + " AND (EXISTS (SELECT 1 FROM connections c WHERE c.status = 'Accepted'"
            + "   AND ((c.requester_id = ? AND c.addressee_id = u.user_id) OR (c.addressee_id = ? AND c.requester_id = u.user_id)))"
            + " OR EXISTS (SELECT 1 FROM member_follows f WHERE f.follower_id = ? AND f.followee_id = u.user_id))) r"
            + " WHERE r.my_response IS NULL ORDER BY r.connections_going DESC, r.starts_at, r.event_id LIMIT ?";

    /** Parameters: reader x3, text x3, format x2, days x2, limit. */
    private static final String UPCOMING = COLUMNS + UPCOMING_ONLY
            + " AND (? = '' OR e.title LIKE ? ESCAPE '!' OR e.description LIKE ? ESCAPE '!' OR e.location LIKE ? ESCAPE '!')"
            + " AND (? = '' OR e.format = ?)"
            + " AND (? = 0 OR e.starts_at < NOW() + INTERVAL ? DAY)"
            + " ORDER BY e.starts_at, e.event_id LIMIT ?";

    /** Organised by the reader, or answered by the reader; soonest upcoming first, then past. Parameters: reader x3, reader x2, limit. */
    private static final String MINE = COLUMNS
            + " AND (e.organizer_id = ? OR EXISTS (SELECT 1 FROM event_attendees ea WHERE ea.event_id = e.event_id AND ea.user_id = ?))"
            + " ORDER BY IFNULL(e.ends_at, e.starts_at) < NOW(), e.starts_at, e.event_id LIMIT ?";

    private static final String INSERT =
            "INSERT INTO events (organizer_id, title, description, format, location, online_link, starts_at, ends_at,"
            + " banner_path) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE =
            "UPDATE events SET title = ?, description = ?, format = ?, location = ?, online_link = ?, starts_at = ?,"
            + " ends_at = ? WHERE event_id = ? AND organizer_id = ?";

    private static final String SET_BANNER = "UPDATE events SET banner_path = ? WHERE event_id = ? AND organizer_id = ?";

    private static final String LOCK_OWN =
            "SELECT banner_path, cancelled_at IS NOT NULL AS cancelled, title FROM events"
            + " WHERE event_id = ? AND organizer_id = ? FOR UPDATE";

    private static final String CANCEL =
            "UPDATE events SET cancelled_at = NOW() WHERE event_id = ? AND organizer_id = ? AND cancelled_at IS NULL";

    private static final String DELETE = "DELETE FROM events WHERE event_id = ? AND organizer_id = ?";

    private static final String RESPOND =
            "INSERT INTO event_attendees (event_id, user_id, response) VALUES (?, ?, ?)"
            + " ON DUPLICATE KEY UPDATE response = VALUES(response)";

    private static final String UNRESPOND = "DELETE FROM event_attendees WHERE event_id = ? AND user_id = ?";

    private static final String BANNER =
            "SELECT e.banner_path FROM events e JOIN users u ON u.user_id = e.organizer_id"
            + " WHERE e.event_id = ? AND" + ConnectionDAO.IN_NETWORK;

    /** Parameters: event, response, limit. */
    private static final String PEOPLE =
            ConnectionDAO.MEMBER_COLUMNS + ", TIMESTAMPDIFF(MINUTE, ea.created_at, NOW()) AS minutes_ago"
            + ConnectionDAO.MEMBER_JOINS + " JOIN event_attendees ea ON ea.user_id = u.user_id"
            + " WHERE ea.event_id = ? AND ea.response = ? AND" + ConnectionDAO.IN_NETWORK
            + " ORDER BY ea.created_at, u.user_id LIMIT ?";

    private static final String RESPONDER_IDS =
            "SELECT ea.user_id FROM event_attendees ea JOIN users a ON a.user_id = ea.user_id"
            + " WHERE ea.event_id = ? AND" + ATTENDEE_ACTIVE;

    private static final String COUNT_UPCOMING_OWN =
            "SELECT COUNT(*) FROM events e WHERE e.organizer_id = ?" + UPCOMING_ONLY;

    /** The organiser's own event, locked. */
    public record Own(String bannerPath, boolean cancelled, String title) {
    }

    public Event findOne(Connection con, int readerId, int eventId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(ONE)) {
            int i = reader(ps, 1, readerId);
            ps.setInt(i, eventId);
            List<Event> events = list(ps, readerId);
            return events.isEmpty() ? null : events.get(0);
        }
    }

    public List<Event> findRecommended(Connection con, int readerId, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(RECOMMENDED)) {
            int i = reader(ps, 1, readerId);
            for (int k = 0; k < 4; k++) {
                ps.setInt(i++, readerId);
            }
            ps.setInt(i, limit);
            return list(ps, readerId);
        }
    }

    /**
     * Upcoming events by text, format ("" for any) and within days (0 for any).
     */
    public List<Event> findUpcoming(Connection con, int readerId, String text, String format, int days, int limit)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPCOMING)) {
            int i = reader(ps, 1, readerId);
            String like = "%" + text.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            ps.setString(i++, text);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setString(i++, format);
            ps.setString(i++, format);
            ps.setInt(i++, days);
            ps.setInt(i++, days);
            ps.setInt(i, limit);
            return list(ps, readerId);
        }
    }

    public List<Event> findMine(Connection con, int readerId, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MINE)) {
            int i = reader(ps, 1, readerId);
            ps.setInt(i++, readerId);
            ps.setInt(i++, readerId);
            ps.setInt(i, limit);
            return list(ps, readerId);
        }
    }

    public int insert(Connection con, int organizerId, Event e, String bannerPath) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, organizerId);
            fill(ps, 2, e);
            if (bannerPath == null) {
                ps.setNull(9, Types.VARCHAR);
            } else {
                ps.setString(9, bannerPath);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public boolean update(Connection con, int organizerId, int eventId, Event e) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE)) {
            fill(ps, 1, e);
            ps.setInt(8, eventId);
            ps.setInt(9, organizerId);
            return ps.executeUpdate() == 1;
        }
    }

    public void setBanner(Connection con, int organizerId, int eventId, String bannerPath) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SET_BANNER)) {
            if (bannerPath == null) {
                ps.setNull(1, Types.VARCHAR);
            } else {
                ps.setString(1, bannerPath);
            }
            ps.setInt(2, eventId);
            ps.setInt(3, organizerId);
            ps.executeUpdate();
        }
    }

    /** The organiser's event, locked until the transaction ends; null if it is not theirs. */
    public Own lockOwn(Connection con, int organizerId, int eventId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LOCK_OWN)) {
            ps.setInt(1, eventId);
            ps.setInt(2, organizerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Own(rs.getString(1), rs.getBoolean(2), rs.getString(3)) : null;
            }
        }
    }

    public boolean cancel(Connection con, int organizerId, int eventId) throws SQLException {
        return own(con, CANCEL, organizerId, eventId);
    }

    public boolean delete(Connection con, int organizerId, int eventId) throws SQLException {
        return own(con, DELETE, organizerId, eventId);
    }

    public void respond(Connection con, int eventId, int userId, String response) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(RESPOND)) {
            ps.setInt(1, eventId);
            ps.setInt(2, userId);
            ps.setString(3, response);
            ps.executeUpdate();
        }
    }

    public void unrespond(Connection con, int eventId, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UNRESPOND)) {
            ps.setInt(1, eventId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    /** The stored banner of an event that members may see, or null. */
    public String findBanner(Connection con, int eventId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(BANNER)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    public List<NetworkMember> findPeople(Connection con, int eventId, String response, int limit) throws SQLException {
        List<NetworkMember> people = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(PEOPLE)) {
            ps.setInt(1, eventId);
            ps.setString(2, response);
            ps.setInt(3, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NetworkMember m = ConnectionDAO.mapMember(rs);
                    m.setMinutesAgo(Math.max(0, rs.getLong("minutes_ago")));
                    people.add(m);
                }
            }
        }
        return people;
    }

    public List<Integer> findResponderIds(Connection con, int eventId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(RESPONDER_IDS)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    public int countUpcomingOwn(Connection con, int organizerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT_UPCOMING_OWN)) {
            ps.setInt(1, organizerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static boolean own(Connection con, String sql, int organizerId, int eventId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ps.setInt(2, organizerId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Title to end time, seven parameters from first. */
    private static void fill(PreparedStatement ps, int first, Event e) throws SQLException {
        ps.setString(first, e.getTitle());
        ps.setString(first + 1, e.getDescription());
        ps.setString(first + 2, e.getFormat());
        setText(ps, first + 3, e.isOnline() ? null : e.getLocation());
        setText(ps, first + 4, e.isOnline() ? e.getOnlineLink() : null);
        ps.setTimestamp(first + 5, Timestamp.valueOf(e.getStartsAt()));
        if (e.getEndsAt() == null) {
            ps.setNull(first + 6, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(first + 6, Timestamp.valueOf(e.getEndsAt()));
        }
    }

    private static void setText(PreparedStatement ps, int index, String text) throws SQLException {
        if (text == null || text.isEmpty()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, text);
        }
    }

    private static int reader(PreparedStatement ps, int first, int readerId) throws SQLException {
        for (int k = 0; k < 3; k++) {
            ps.setInt(first + k, readerId);
        }
        return first + 3;
    }

    private static List<Event> list(PreparedStatement ps, int readerId) throws SQLException {
        List<Event> events = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Event e = new Event();
                e.setOrganizer(ConnectionDAO.mapMember(rs));
                e.setEventId(rs.getInt("event_id"));
                e.setTitle(rs.getString("title"));
                e.setDescription(rs.getString("description"));
                e.setFormat(rs.getString("format"));
                e.setLocation(rs.getString("location"));
                e.setOnlineLink(rs.getString("online_link"));
                e.setStartsAt(rs.getObject("starts_at", LocalDateTime.class));
                e.setEndsAt(rs.getObject("ends_at", LocalDateTime.class));
                e.setBanner(rs.getBoolean("has_banner"));
                e.setCancelled(rs.getBoolean("cancelled"));
                e.setInterested(rs.getInt("interested"));
                e.setAttending(rs.getInt("attending"));
                e.setMyResponse(rs.getString("my_response"));
                e.setConnectionsGoing(rs.getInt("connections_going"));
                e.setMine(e.getOrganizer().getUserId() == readerId);
                events.add(e);
            }
        }
        return events;
    }
}
