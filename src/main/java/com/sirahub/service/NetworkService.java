package com.sirahub.service;

import com.sirahub.dao.ConnectionDAO;
import com.sirahub.dao.StatsDAO;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.model.NetworkMember;
import com.sirahub.model.NetworkOverview;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.SQLTransactionRollbackException;
import java.util.List;

/**
 * My Network (Phase 2 of the expansion): finding members, connection requests
 * and connections. Every change runs in one transaction that first locks the
 * row of the pair, so two clicks at once, or two members asking each other at
 * the same moment, still leave exactly one row.
 *
 * The other member is always named by their user id. Who acts is always the
 * signed-in member, never a value from the form.
 */
public class NetworkService {

    /** What happened, for the message on the next page. */
    public enum Outcome {
        SENT, ACCEPTED, DECLINED, WITHDRAWN, REMOVED,
        ALREADY_SENT, ALREADY_CONNECTED, LIMIT, NOT_FOUND
    }

    /** Waiting requests one member may have sent at a time. Stops mass requests. */
    public static final int MAX_SENT = 100;
    public static final int MIN_SEARCH = 2;
    public static final int MAX_SEARCH = 100;
    private static final int SEARCH_RESULTS = 30;
    private static final int LIST_LIMIT = 200;
    private static final int ATTEMPTS = 3;

    static final String REQUEST_KEY = "notify.connection.request";
    static final String ACCEPTED_KEY = "notify.connection.accepted";

    private final ConnectionDAO connectionDAO = new ConnectionDAO();
    private final StatsDAO statsDAO = new StatsDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    /** The page of the member. "query" is searched when it has at least two characters. */
    public NetworkOverview overview(int readerId, String query) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            String text = query == null ? "" : query.strip();
            List<NetworkMember> results = isSearchable(text)
                    ? connectionDAO.search(con, readerId, text, SEARCH_RESULTS) : null;
            if (results != null) {
                // Each member in the results counts a search appearance (profile analytics).
                statsDAO.recordAppearances(con, readerId, results.stream().map(NetworkMember::getUserId).toList());
            }
            return new NetworkOverview(
                    connectionDAO.findReceived(con, readerId, LIST_LIMIT),
                    connectionDAO.findSent(con, readerId, LIST_LIMIT),
                    connectionDAO.findConnected(con, readerId, LIST_LIMIT),
                    connectionDAO.countConnected(con, readerId),
                    results);
        }
    }

    public static boolean isSearchable(String text) {
        int length = text.codePointCount(0, text.length());
        return length >= MIN_SEARCH && length <= MAX_SEARCH;
    }

    /** How the reader and another member are connected; null if that member is not in the network. */
    public NetworkMember relation(int readerId, int otherId) throws SQLException {
        if (readerId == otherId) {
            return null;
        }
        try (Connection con = DBConnection.getConnection()) {
            NetworkMember other = connectionDAO.findMember(con, otherId);
            if (other != null) {
                other.setState(connectionDAO.lockPair(con, readerId, otherId));
            }
            return other;
        }
    }

    public boolean areConnected(int me, int otherId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return me != otherId && connectionDAO.areConnected(con, me, otherId);
        }
    }

    /**
     * Asks another member to connect. If they already asked the reader, this
     * accepts their request instead of sending a second one.
     */
    public Outcome connect(int me, String myName, int otherId) throws SQLException {
        return inTransaction(me, otherId, con -> {
            NetworkMember.State state = connectionDAO.lockPair(con, me, otherId);
            switch (state) {
                case CONNECTED:
                    return Outcome.ALREADY_CONNECTED;
                case SENT:
                    return Outcome.ALREADY_SENT;
                case RECEIVED:
                    return acceptLocked(con, me, myName, otherId);
                default:
                    if (connectionDAO.countSent(con, me) >= MAX_SENT) {
                        return Outcome.LIMIT;
                    }
                    connectionDAO.insert(con, me, otherId);
                    tell(con, otherId, REQUEST_KEY, myName, me);
                    return Outcome.SENT;
            }
        });
    }

    /** Accepts the request the other member sent. */
    public Outcome accept(int me, String myName, int otherId) throws SQLException {
        return inTransaction(me, otherId, con -> {
            NetworkMember.State state = connectionDAO.lockPair(con, me, otherId);
            if (state == NetworkMember.State.CONNECTED) {
                return Outcome.ALREADY_CONNECTED;
            }
            return state == NetworkMember.State.RECEIVED ? acceptLocked(con, me, myName, otherId) : Outcome.NOT_FOUND;
        });
    }

    /** Declines the request the other member sent. They are not told. */
    public Outcome decline(int me, int otherId) throws SQLException {
        return inTransaction(me, otherId, con -> {
            connectionDAO.lockPair(con, me, otherId);
            if (!connectionDAO.deletePending(con, otherId, me)) {
                return Outcome.NOT_FOUND;
            }
            notificationDAO.markPageRead(con, me, page(otherId));
            return Outcome.DECLINED;
        });
    }

    /** Takes back a request the reader sent. */
    public Outcome withdraw(int me, int otherId) throws SQLException {
        return inTransaction(me, otherId, con -> {
            connectionDAO.lockPair(con, me, otherId);
            if (!connectionDAO.deletePending(con, me, otherId)) {
                return Outcome.NOT_FOUND;
            }
            notificationDAO.markPageRead(con, otherId, page(me));
            return Outcome.WITHDRAWN;
        });
    }

    /** Ends a connection. The other member is not told. */
    public Outcome remove(int me, int otherId) throws SQLException {
        return inTransaction(me, otherId, con -> {
            connectionDAO.lockPair(con, me, otherId);
            return connectionDAO.deleteAccepted(con, me, otherId) ? Outcome.REMOVED : Outcome.NOT_FOUND;
        });
    }

    private Outcome acceptLocked(Connection con, int me, String myName, int otherId) throws SQLException {
        if (!connectionDAO.accept(con, otherId, me)) {
            return Outcome.NOT_FOUND;
        }
        notificationDAO.markPageRead(con, me, page(otherId));
        tell(con, otherId, ACCEPTED_KEY, myName, me);
        return Outcome.ACCEPTED;
    }

    /** One unread notification per kind and member is enough. */
    private void tell(Connection con, int userId, String key, String fromName, int fromId) throws SQLException {
        String page = page(fromId);
        if (!notificationDAO.hasUnread(con, userId, key, page)) {
            notificationDAO.insertMemberNews(con, userId, fromId, key, fromName, page);
        }
    }

    /** Where a network notification leads: the My Network page, marked with who it is about. */
    static String page(int fromId) {
        return "/network?from=" + fromId;
    }

    @FunctionalInterface
    private interface Work {
        Outcome run(Connection con) throws SQLException;
    }

    /**
     * Runs the work for an active member of the network other than oneself.
     * A pair that two requests create at the same moment, or a deadlock
     * between them, is tried again: the second attempt sees the first row.
     */
    private Outcome inTransaction(int me, int otherId, Work work) throws SQLException {
        if (me == otherId) {
            return Outcome.NOT_FOUND;
        }
        for (int attempt = 1; ; attempt++) {
            try (Connection con = DBConnection.getConnection()) {
                // Reads see what other requests committed; the pair row is locked before anything is decided.
                con.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
                con.setAutoCommit(false);
                try {
                    connectionDAO.lockPair(con, me, otherId);
                    if (connectionDAO.findMember(con, otherId) == null) {
                        con.rollback();
                        return Outcome.NOT_FOUND;
                    }
                    Outcome outcome = work.run(con);
                    con.commit();
                    return outcome;
                } catch (SQLIntegrityConstraintViolationException | SQLTransactionRollbackException e) {
                    con.rollback();
                    if (attempt >= ATTEMPTS) {
                        throw e;
                    }
                } catch (SQLException | RuntimeException e) {
                    con.rollback();
                    throw e;
                }
            }
        }
    }
}
