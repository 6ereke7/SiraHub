package com.sirahub.service;

import com.sirahub.dao.AccountEventDAO;
import com.sirahub.dao.AdminDAO;
import com.sirahub.util.DBConnection;

import jakarta.servlet.http.HttpServletRequest;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Writes the account activity log (FR-44). AccessFilter tells it, for each
 * request, the address and browser the request came from, so services can
 * record an event without a request at hand. A sign-in must never fail because
 * the log could not be written: record() logs the problem and goes on.
 */
public final class AccountEvents {

    private static final Logger LOG = Logger.getLogger(AccountEvents.class.getName());

    private static final AccountEventDAO DAO = new AccountEventDAO();

    private record Client(String ip, String userAgent) {
    }

    private static final ThreadLocal<Client> CLIENT = new ThreadLocal<>();

    private AccountEvents() {
    }

    /** Called by AccessFilter at the start of a request. */
    public static void begin(HttpServletRequest request) {
        CLIENT.set(new Client(request.getRemoteAddr(), request.getHeader("User-Agent")));
    }

    /** Called by AccessFilter when the request is done. */
    public static void end() {
        CLIENT.remove();
    }

    /** Records an event on its own connection. */
    public static void record(int userId, String event) {
        if (userId <= 0) {
            return;
        }
        try (Connection con = DBConnection.getConnection()) {
            record(con, userId, event);
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Account event not recorded: " + event + ", user_id=" + userId, e);
        }
    }

    /** Records an event in the caller's transaction, so it is kept only if the change is. */
    public static void record(Connection con, int userId, String event) throws SQLException {
        Client client = CLIENT.get();
        DAO.insert(con, userId, event, client == null ? null : client.ip(),
                client == null ? null : client.userAgent());
    }

    /** One page of the log for the Admin. */
    public static AdminDAO.Page<AccountEventDAO.Event> find(String query, String event, int userId, int page)
            throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return DAO.find(con, query, event, userId, page);
        }
    }
}
