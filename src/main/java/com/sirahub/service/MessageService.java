package com.sirahub.service;

import com.sirahub.dao.ConnectionDAO;
import com.sirahub.dao.MessageDAO;
import com.sirahub.dao.MessageDAO.Attachment;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.model.Conversation;
import com.sirahub.model.Message;
import com.sirahub.model.MessageThread;
import com.sirahub.model.NetworkMember;
import com.sirahub.service.MessageFileStorage.Stored;
import com.sirahub.util.DBConnection;
import com.sirahub.util.Presence;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Private messages (Phase 3 of the expansion). Only connected, active members
 * write to each other. A member reads only conversations they are part of,
 * and opens only the files sent in them.
 */
public class MessageService {

    /** What happened to a message the reader tried to send. */
    public enum Outcome {
        SENT, NOT_CONNECTED, NOT_FOUND
    }

    public static final int MAX_BODY = 2000;
    private static final int CONVERSATIONS = 50;
    private static final int THREAD_MESSAGES = 100;
    private static final int CONTACTS = 200;
    private static final int MAX_SEARCH = 100;
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cntrl}&&[^\n\t]]");

    static final String MESSAGE_KEY = "notify.message";

    private final MessageDAO messageDAO = new MessageDAO();
    private final com.sirahub.dao.SettingsDAO settingsDAO = new com.sirahub.dao.SettingsDAO();
    private final ConnectionDAO connectionDAO = new ConnectionDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    public List<Conversation> conversations(int readerId) throws SQLException {
        return conversations(readerId, null);
    }

    /** The reader's conversations, newest first; with words, only those that contain them. */
    public List<Conversation> conversations(int readerId, String words) throws SQLException {
        String search = words == null ? null : words.strip();
        if (search != null && search.length() > MAX_SEARCH) {
            search = search.substring(0, MAX_SEARCH);
        }
        try (Connection con = DBConnection.getConnection()) {
            List<Conversation> list = messageDAO.findConversations(con, readerId, search, CONVERSATIONS);
            for (Conversation talk : list) {
                talk.getMember().setOnline(Presence.isOnline(talk.getMember().getUserId()));
            }
            return list;
        }
    }

    /** Connections to start a conversation with. */
    public List<NetworkMember> contacts(int readerId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            List<NetworkMember> list = connectionDAO.findConnected(con, readerId, CONTACTS);
            for (NetworkMember member : list) {
                member.setOnline(Presence.isOnline(member.getUserId()));
            }
            return list;
        }
    }

    /**
     * The conversation with another member, or null if there is none to show:
     * the member is not active in the network, or they were never connected and
     * never wrote. Opening it marks their messages, and the notification about
     * them, as read.
     */
    public MessageThread open(int readerId, int otherId) throws SQLException {
        if (readerId == otherId) {
            return null;
        }
        try (Connection con = DBConnection.getConnection()) {
            NetworkMember other = connectionDAO.findMember(con, otherId);
            if (other == null) {
                return null;
            }
            boolean connected = connectionDAO.areConnected(con, readerId, otherId);
            if (!connected && !messageDAO.hasHistory(con, readerId, otherId)) {
                return null;
            }
            other.setState(connected ? NetworkMember.State.CONNECTED : NetworkMember.State.NONE);
            other.setOnline(Presence.isOnline(otherId));
            messageDAO.markRead(con, readerId, otherId);
            notificationDAO.markPageRead(con, readerId, page(otherId));
            List<Message> messages = messageDAO.findThread(con, readerId, otherId, THREAD_MESSAGES);
            if (!settingsDAO.readReceipts(con, readerId, otherId)) {
                hideReadState(messages);
            }
            return new MessageThread(other, messages, connected);
        }
    }

    /** What changed in an open conversation since the newest message the page shows. */
    public record Updates(NetworkMember member, List<Message> messages, int readUpTo, boolean online) {
    }

    /**
     * New messages of a conversation the reader has open, which are now read,
     * the newest message of the reader that the other member has read, and
     * whether they are online. Null if the reader may not open it.
     */
    public Updates updates(int readerId, int otherId, int afterId) throws SQLException {
        if (readerId == otherId) {
            return null;
        }
        try (Connection con = DBConnection.getConnection()) {
            NetworkMember other = connectionDAO.findMember(con, otherId);
            if (other == null
                    || !connectionDAO.areConnected(con, readerId, otherId) && !messageDAO.hasHistory(con, readerId, otherId)) {
                return null;
            }
            other.setOnline(Presence.isOnline(otherId));
            List<Message> fresh = messageDAO.findThreadAfter(con, readerId, otherId, Math.max(0, afterId), THREAD_MESSAGES);
            if (fresh.stream().anyMatch(m -> !m.isMine())) {
                messageDAO.markRead(con, readerId, otherId);
                notificationDAO.markPageRead(con, readerId, page(otherId));
            }
            // Settings > Data privacy > Read receipts: off in either member hides them both ways.
            boolean receipts = settingsDAO.readReceipts(con, readerId, otherId);
            if (!receipts) {
                hideReadState(fresh);
            }
            return new Updates(other, fresh, receipts ? messageDAO.readUpTo(con, readerId, otherId) : 0,
                    other.isOnline());
        }
    }

    /** The reader's own messages show only "Sent", never "Read". */
    private static void hideReadState(List<Message> messages) {
        for (Message message : messages) {
            if (message.isMine()) {
                message.setRead(false);
            }
        }
    }

    /** Marks the conversation unread again for the reader. Returns false if the other member never wrote. */
    public boolean markUnread(int readerId, int otherId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return readerId != otherId && messageDAO.markUnread(con, readerId, otherId);
        }
    }

    /** A file of a conversation of the reader: the stored file, its name and whether it is a picture; or null. */
    public record OpenedFile(Path file, String name, boolean image, String contentType) {
    }

    public OpenedFile attachment(int readerId, int messageId) throws SQLException {
        Attachment attachment;
        try (Connection con = DBConnection.getConnection()) {
            attachment = messageDAO.findAttachment(con, messageId, readerId);
        }
        if (attachment == null) {
            return null;
        }
        Path file = MessageFileStorage.find(attachment.storedName());
        return file == null ? null : new OpenedFile(file, attachment.name(), "Image".equals(attachment.type()),
                MessageFileStorage.contentType(attachment.storedName()));
    }

    /** Sends a message without a file. */
    public Outcome send(int senderId, String senderName, int otherId, String body)
            throws ValidationException, SQLException {
        try {
            return send(senderId, senderName, otherId, body, null, null);
        } catch (IOException e) {
            throw new IllegalStateException("No file was sent, so nothing was read.", e);
        }
    }

    /**
     * Sends a message, with a file or picture when file is not null. The text
     * is kept as typed, apart from spaces at the ends; pages escape it. A
     * message with a file may have no text.
     */
    public Outcome send(int senderId, String senderName, int otherId, String body, InputStream file, String fileName)
            throws ValidationException, SQLException, IOException {
        String text = body == null ? "" : body.strip().replace("\r\n", "\n").replace('\r', '\n');
        if (text.isEmpty() && file == null) {
            throw new ValidationException(Map.of("body", "error.message.empty"));
        }
        if (text.codePointCount(0, text.length()) > MAX_BODY) {
            throw new ValidationException(Map.of("body", "error.message.long"));
        }
        if (CONTROL_CHARS.matcher(text).find()) {
            throw new ValidationException(Map.of("body", "error.message.characters"));
        }
        if (senderId == otherId) {
            return Outcome.NOT_FOUND;
        }
        try (Connection con = DBConnection.getConnection()) {
            // A file is only stored for a member the sender may write to.
            if (connectionDAO.findMember(con, otherId) == null || !connectionDAO.areConnected(con, senderId, otherId)) {
                return messageDAO.hasHistory(con, senderId, otherId) && connectionDAO.findMember(con, otherId) != null
                        ? Outcome.NOT_CONNECTED : Outcome.NOT_FOUND;
            }
        }
        Stored stored = file == null ? null : MessageFileStorage.store(file, fileName);
        boolean saved = false;
        try (Connection con = DBConnection.getConnection()) {
            // Every read sees what other requests committed, so two messages sent at the same moment
            // still create only one unread notification.
            con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            con.setAutoCommit(false);
            try {
                // Locks the pair first, so a connection removed at this moment cannot let a message through.
                NetworkMember.State state = connectionDAO.lockPair(con, senderId, otherId);
                if (connectionDAO.findMember(con, otherId) == null) {
                    con.rollback();
                    return Outcome.NOT_FOUND;
                }
                if (state != NetworkMember.State.CONNECTED) {
                    boolean history = messageDAO.hasHistory(con, senderId, otherId);
                    con.rollback();
                    return history ? Outcome.NOT_CONNECTED : Outcome.NOT_FOUND;
                }
                if (stored == null) {
                    messageDAO.insert(con, senderId, otherId, text);
                } else {
                    messageDAO.insert(con, senderId, otherId, text, stored.storedName(), stored.name(), stored.type(),
                            stored.size());
                }
                String page = page(senderId);
                if (!notificationDAO.hasUnread(con, otherId, MESSAGE_KEY, page)) {
                    notificationDAO.insertMemberNews(con, otherId, senderId, MESSAGE_KEY, senderName, page);
                }
                con.commit();
                saved = true;
                return Outcome.SENT;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } finally {
            if (!saved && stored != null) {
                // Nothing refers to the file, so it must not stay behind.
                MessageFileStorage.delete(stored.storedName());
            }
        }
    }

    /** Where a message notification leads. */
    static String page(int senderId) {
        return "/messages/with?id=" + senderId;
    }
}
