package com.sirahub.dao;

import com.sirahub.model.Conversation;
import com.sirahub.model.Message;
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
 * Private messages between two members (Phase 3 of the expansion). Every
 * query names the reader as sender or recipient, so a member can never read
 * a message between two other members, or open their files.
 */
public class MessageDAO {

    private static final String MESSAGE_COLUMNS =
            " m.message_id, m.sender_id, m.body, m.read_at, m.attachment_type, m.attachment_name, m.attachment_size,"
            + " m.created_at, DATE(m.created_at) = CURRENT_DATE AS sent_today,"
            + " TIMESTAMPDIFF(MINUTE, m.created_at, NOW()) AS minutes_ago";

    /**
     * The latest message with each other member, newest conversation first.
     * Inactive members are left out. %s is an extra condition (the search).
     */
    private static final String CONVERSATIONS =
            ConnectionDAO.MEMBER_COLUMNS + ", t.unread," + MESSAGE_COLUMNS
            + " FROM (SELECT IF(sender_id = ?, recipient_id, sender_id) AS other_id, MAX(message_id) AS last_id,"
            + "   SUM(recipient_id = ? AND read_at IS NULL) AS unread"
            + "   FROM messages WHERE sender_id = ? OR recipient_id = ? GROUP BY other_id) t"
            + " JOIN messages m ON m.message_id = t.last_id"
            + ConnectionDAO.MEMBER_JOINS.replace(" FROM users u", " JOIN users u ON u.user_id = t.other_id")
            + " WHERE" + ConnectionDAO.IN_NETWORK + "%s"
            + " ORDER BY t.last_id DESC LIMIT ?";

    /** The name, or any message or file name of the conversation, contains the words. Parameters: text, reader, reader, text, text. */
    private static final String SEARCH =
            " AND (u.full_name LIKE ? ESCAPE '!' OR EXISTS (SELECT 1 FROM messages s"
            + " WHERE ((s.sender_id = ? AND s.recipient_id = t.other_id) OR (s.sender_id = t.other_id AND s.recipient_id = ?))"
            + " AND (s.body LIKE ? ESCAPE '!' OR s.attachment_name LIKE ? ESCAPE '!')))";

    private static final String PAIR =
            " FROM messages m WHERE ((m.sender_id = ? AND m.recipient_id = ?) OR (m.sender_id = ? AND m.recipient_id = ?))";

    private static final String THREAD =
            "SELECT * FROM (SELECT" + MESSAGE_COLUMNS + PAIR
            + " ORDER BY m.message_id DESC LIMIT ?) t ORDER BY message_id";

    private static final String THREAD_AFTER =
            "SELECT" + MESSAGE_COLUMNS + PAIR + " AND m.message_id > ? ORDER BY m.message_id LIMIT ?";

    private static final String HAS_HISTORY =
            "SELECT 1 FROM messages WHERE (sender_id = ? AND recipient_id = ?) OR (sender_id = ? AND recipient_id = ?) LIMIT 1";

    private static final String INSERT =
            "INSERT INTO messages (sender_id, recipient_id, body, attachment_path, attachment_name, attachment_type,"
            + " attachment_size) VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String MARK_READ =
            "UPDATE messages SET read_at = NOW() WHERE recipient_id = ? AND sender_id = ? AND read_at IS NULL";

    /** The newest message the other member sent becomes unread again. */
    private static final String MARK_UNREAD =
            "UPDATE messages SET read_at = NULL WHERE recipient_id = ? AND sender_id = ?"
            + " ORDER BY message_id DESC LIMIT 1";

    private static final String READ_UP_TO =
            "SELECT IFNULL(MAX(message_id), 0) FROM messages WHERE sender_id = ? AND recipient_id = ? AND read_at IS NOT NULL";

    private static final String ATTACHMENT =
            "SELECT attachment_path, attachment_name, attachment_type FROM messages"
            + " WHERE message_id = ? AND (sender_id = ? OR recipient_id = ?) AND attachment_path IS NOT NULL";

    /** A file sent in a conversation of the reader. */
    public record Attachment(String storedName, String name, String type) {
    }

    public List<Conversation> findConversations(Connection con, int readerId, int limit) throws SQLException {
        return findConversations(con, readerId, null, limit);
    }

    /**
     * The conversations of the reader, newest first; with words, only those
     * whose name or messages contain them.
     */
    public List<Conversation> findConversations(Connection con, int readerId, String words, int limit)
            throws SQLException {
        boolean search = words != null && !words.isBlank();
        List<Conversation> list = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(String.format(CONVERSATIONS, search ? SEARCH : ""))) {
            int i = 1;
            ps.setInt(i++, readerId);
            ps.setInt(i++, readerId);
            ps.setInt(i++, readerId);
            ps.setInt(i++, readerId);
            if (search) {
                String like = "%" + words.strip().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
                ps.setString(i++, like);
                ps.setInt(i++, readerId);
                ps.setInt(i++, readerId);
                ps.setString(i++, like);
                ps.setString(i++, like);
            }
            ps.setInt(i, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NetworkMember member = ConnectionDAO.mapMember(rs);
                    list.add(new Conversation(member, mapMessage(rs, readerId), rs.getInt("unread")));
                }
            }
        }
        return list;
    }

    /** The latest messages of two members, oldest first. */
    public List<Message> findThread(Connection con, int readerId, int otherId, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(THREAD)) {
            pair(ps, readerId, otherId);
            ps.setInt(5, limit);
            return messages(ps, readerId);
        }
    }

    /** The messages of two members after the given one, oldest first. */
    public List<Message> findThreadAfter(Connection con, int readerId, int otherId, int afterId, int limit)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(THREAD_AFTER)) {
            pair(ps, readerId, otherId);
            ps.setInt(5, afterId);
            ps.setInt(6, limit);
            return messages(ps, readerId);
        }
    }

    public boolean hasHistory(Connection con, int readerId, int otherId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(HAS_HISTORY)) {
            pair(ps, readerId, otherId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void insert(Connection con, int senderId, int recipientId, String body) throws SQLException {
        insert(con, senderId, recipientId, body, null, null, null, 0);
    }

    /** Stores a message, with a file when storedName is not null, and returns its id. */
    public int insert(Connection con, int senderId, int recipientId, String body, String storedName,
            String fileName, String fileType, int fileSize) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, senderId);
            ps.setInt(2, recipientId);
            ps.setString(3, body);
            if (storedName == null) {
                ps.setNull(4, Types.VARCHAR);
                ps.setNull(5, Types.VARCHAR);
                ps.setNull(6, Types.VARCHAR);
                ps.setNull(7, Types.INTEGER);
            } else {
                ps.setString(4, storedName);
                ps.setString(5, fileName);
                ps.setString(6, fileType);
                ps.setInt(7, fileSize);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /** Marks what the other member sent to the reader as read. */
    public int markRead(Connection con, int readerId, int otherId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MARK_READ)) {
            ps.setInt(1, readerId);
            ps.setInt(2, otherId);
            return ps.executeUpdate();
        }
    }

    /** Marks the newest message from the other member unread. Returns false if they never wrote. */
    public boolean markUnread(Connection con, int readerId, int otherId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MARK_UNREAD)) {
            ps.setInt(1, readerId);
            ps.setInt(2, otherId);
            return ps.executeUpdate() == 1;
        }
    }

    /** The newest message of the reader that the other member has read, or 0. */
    public int readUpTo(Connection con, int readerId, int otherId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(READ_UP_TO)) {
            ps.setInt(1, readerId);
            ps.setInt(2, otherId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** The file of a message, or null if there is none or the reader did not send or receive it. */
    public Attachment findAttachment(Connection con, int messageId, int readerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(ATTACHMENT)) {
            ps.setInt(1, messageId);
            ps.setInt(2, readerId);
            ps.setInt(3, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Attachment(rs.getString(1), rs.getString(2), rs.getString(3)) : null;
            }
        }
    }

    private static void pair(PreparedStatement ps, int readerId, int otherId) throws SQLException {
        ps.setInt(1, readerId);
        ps.setInt(2, otherId);
        ps.setInt(3, otherId);
        ps.setInt(4, readerId);
    }

    private static List<Message> messages(PreparedStatement ps, int readerId) throws SQLException {
        List<Message> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapMessage(rs, readerId));
            }
        }
        return list;
    }

    private static Message mapMessage(ResultSet rs, int readerId) throws SQLException {
        Message m = new Message();
        m.setMessageId(rs.getInt("message_id"));
        m.setSenderId(rs.getInt("sender_id"));
        m.setBody(rs.getString("body"));
        m.setMine(m.getSenderId() == readerId);
        m.setRead(rs.getTimestamp("read_at") != null);
        m.setMinutesAgo(Math.max(0, rs.getLong("minutes_ago")));
        java.sql.Timestamp sent = rs.getTimestamp("created_at");
        m.setSentAt(sent == null ? null : new java.util.Date(sent.getTime()));
        m.setSentToday(rs.getBoolean("sent_today"));
        m.setAttachmentType(rs.getString("attachment_type"));
        m.setAttachmentName(rs.getString("attachment_name"));
        m.setAttachmentSize(rs.getInt("attachment_size"));
        return m;
    }
}
