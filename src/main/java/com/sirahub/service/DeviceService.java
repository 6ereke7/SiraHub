package com.sirahub.service;

import com.sirahub.dao.SecurityDAO;
import com.sirahub.dao.SecurityDAO.Device;
import com.sirahub.util.DBConnection;
import com.sirahub.util.SessionUtil;
import com.sirahub.util.Tokens;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Settings > Security > Signed-in devices. Every sign-in on a browser gets a
 * row in user_sessions and a random token: the session keeps the token, and a
 * "Remember me" cookie carries it too. AccessFilter checks the token on every
 * page, so a device signed out from another one is signed out at its next click,
 * and its "Remember me" cookie no longer works.
 */
public class DeviceService {

    /** A session ends after 30 minutes without a click (web.xml). */
    public static final int SESSION_MINUTES = 30;
    /** A "Remember me" cookie lasts 30 days (RememberMe). */
    public static final int REMEMBER_DAYS = 30;

    private final SecurityDAO securityDAO = new SecurityDAO();

    /** Records a sign-in of the active account on this browser and keeps its token in the session. */
    public String start(HttpServletRequest request, int userId, boolean remembered) throws SQLException {
        String token = Tokens.newToken();
        try (Connection con = DBConnection.getConnection()) {
            securityDAO.insertDevice(con, userId, Tokens.hash(token), request.getHeader("User-Agent"),
                    request.getRemoteAddr(), remembered);
        }
        SessionUtil.storeDevice(request, userId, token);
        return token;
    }

    /**
     * Checks the active account's device on this browser. A session without a token (one started before this
     * feature, or after switching accounts) gets one. Returns false if the device was signed out elsewhere.
     */
    public boolean check(HttpServletRequest request, int userId) throws SQLException {
        String token = SessionUtil.device(request, userId);
        if (token == null) {
            start(request, userId, false);
            return true;
        }
        try (Connection con = DBConnection.getConnection()) {
            Device device = securityDAO.findDevice(con, Tokens.hash(token));
            if (device == null || device.revoked() || device.userId() != userId) {
                return false;
            }
            if (device.minutesAgo() >= 1) {
                securityDAO.touchDevice(con, device.sessionId());
            }
            return true;
        }
    }

    /** A "Remember me" cookie came back: true if its device was not signed out. Keeps the token in the session. */
    public boolean resume(HttpServletRequest request, int userId, String token) throws SQLException {
        if (token == null || token.isEmpty()) {
            return false;
        }
        try (Connection con = DBConnection.getConnection()) {
            Device device = securityDAO.findDevice(con, Tokens.hash(token));
            if (device == null || device.revoked() || device.userId() != userId) {
                return false;
            }
            securityDAO.touchDevice(con, device.sessionId());
        }
        SessionUtil.storeDevice(request, userId, token);
        return true;
    }

    /** "Remember me" was ticked at this sign-in. */
    public void markRemembered(String token) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            securityDAO.rememberDevice(con, Tokens.hash(token));
        }
    }

    /** Logout: every account of this browser session is signed out here. */
    public void signOutHere(HttpServletRequest request) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            for (String token : SessionUtil.devices(request)) {
                securityDAO.revokeByToken(con, Tokens.hash(token));
            }
        }
    }

    /** One account of this browser session is signed out here. */
    public void signOutHere(HttpServletRequest request, int userId) throws SQLException {
        String token = SessionUtil.device(request, userId);
        if (token != null) {
            try (Connection con = DBConnection.getConnection()) {
                securityDAO.revokeByToken(con, Tokens.hash(token));
            }
        }
    }

    /** The devices where the account may still be signed in. */
    public List<Device> list(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return securityDAO.listDevices(con, userId, SESSION_MINUTES, REMEMBER_DAYS);
        }
    }

    /** The id of this browser's device for the account, or 0. */
    public int currentId(HttpServletRequest request, int userId) throws SQLException {
        String token = SessionUtil.device(request, userId);
        if (token == null) {
            return 0;
        }
        try (Connection con = DBConnection.getConnection()) {
            Device device = securityDAO.findDevice(con, Tokens.hash(token));
            return device == null ? 0 : device.sessionId();
        }
    }

    /** Signs one device of the account out. Returns false if it is not one of the account's open devices. */
    public boolean revoke(int userId, int sessionId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return securityDAO.revokeDevice(con, userId, sessionId);
        }
    }

    /** Signs out every other device of the account; this browser stays signed in. Returns how many. */
    public int revokeOthers(HttpServletRequest request, int userId) throws SQLException {
        String token = SessionUtil.device(request, userId);
        try (Connection con = DBConnection.getConnection()) {
            return securityDAO.revokeOthers(con, userId, token == null ? null : Tokens.hash(token));
        }
    }
}
