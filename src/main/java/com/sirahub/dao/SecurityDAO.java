package com.sirahub.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

/**
 * Settings > Security: signed-in devices (user_sessions), two-step login
 * (users.totp_*, user_recovery_codes) and changing the email address
 * (users.pending_email, email_token_*). Only hashes of tokens and codes are
 * stored. Methods take a Connection from the caller, like the other DAOs.
 */
public class SecurityDAO {

    // ---------- signed-in devices ----------

    /** One sign-in on a browser. */
    public record Device(int sessionId, int userId, String userAgent, String ipAddress, boolean remembered,
            long minutesAgo, java.time.LocalDateTime signedInAt, boolean revoked) {
        public String getBrowser() { return com.sirahub.util.DeviceLabel.browser(userAgent); }
        public String getSystem() { return com.sirahub.util.DeviceLabel.system(userAgent); }
        public int getSessionId() { return sessionId; }
        public String getIpAddress() { return ipAddress; }
        public boolean isRemembered() { return remembered; }
        public long getMinutesAgo() { return minutesAgo; }
        public java.time.LocalDateTime getSignedInAt() { return signedInAt; }
    }

    private static final String DEVICE_COLUMNS =
            "SELECT session_id, user_id, user_agent, ip_address, remembered, created_at, revoked_at IS NOT NULL AS revoked,"
            + " GREATEST(0, TIMESTAMPDIFF(MINUTE, last_seen_at, NOW())) AS minutes_ago FROM user_sessions";

    /** Records a new sign-in. */
    public void insertDevice(Connection con, int userId, String tokenHash, String userAgent, String ipAddress,
            boolean remembered) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO user_sessions"
                + " (user_id, token_hash, user_agent, ip_address, remembered, last_seen_at) VALUES (?, ?, ?, ?, ?, NOW())")) {
            ps.setInt(1, userId);
            ps.setString(2, tokenHash);
            ps.setString(3, cut(userAgent, 255));
            ps.setString(4, cut(ipAddress, 45));
            ps.setBoolean(5, remembered);
            ps.executeUpdate();
        }
    }

    /** The device with this token hash, signed out or not, or null. */
    public Device findDevice(Connection con, String tokenHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DEVICE_COLUMNS + " WHERE token_hash = ?")) {
            ps.setString(1, tokenHash);
            List<Device> devices = devices(ps);
            return devices.isEmpty() ? null : devices.get(0);
        }
    }

    /** Notes that the device was used now. */
    public void touchDevice(Connection con, int sessionId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE user_sessions SET last_seen_at = NOW() WHERE session_id = ? AND revoked_at IS NULL")) {
            ps.setInt(1, sessionId);
            ps.executeUpdate();
        }
    }

    /** Marks the device as remembered (its "Remember me" cookie was set). */
    public void rememberDevice(Connection con, String tokenHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE user_sessions SET remembered = 1 WHERE token_hash = ? AND revoked_at IS NULL")) {
            ps.setString(1, tokenHash);
            ps.executeUpdate();
        }
    }

    /**
     * The devices of an account that can still be in use, most recently used first: a remembered device for
     * rememberDays after its last use, any other for sessionMinutes (after that its session has ended anyway).
     */
    public List<Device> listDevices(Connection con, int userId, int sessionMinutes, int rememberDays)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DEVICE_COLUMNS + " WHERE user_id = ? AND revoked_at IS NULL"
                + " AND (last_seen_at > NOW() - INTERVAL ? MINUTE OR (remembered = 1 AND last_seen_at > NOW() - INTERVAL ? DAY))"
                + " ORDER BY last_seen_at DESC, session_id DESC")) {
            ps.setInt(1, userId);
            ps.setInt(2, sessionMinutes);
            ps.setInt(3, rememberDays);
            return devices(ps);
        }
    }

    /** Signs one device of the account out. Returns false if it is not this account's or already signed out. */
    public boolean revokeDevice(Connection con, int userId, int sessionId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE user_sessions SET revoked_at = NOW()"
                + " WHERE session_id = ? AND user_id = ? AND revoked_at IS NULL")) {
            ps.setInt(1, sessionId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Signs out the device with this token hash (logout on that device). */
    public void revokeByToken(Connection con, String tokenHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE user_sessions SET revoked_at = NOW() WHERE token_hash = ? AND revoked_at IS NULL")) {
            ps.setString(1, tokenHash);
            ps.executeUpdate();
        }
    }

    /** Signs out every device of the account except the one with this token hash (null: every device). */
    public int revokeOthers(Connection con, int userId, String keepTokenHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE user_sessions SET revoked_at = NOW()"
                + " WHERE user_id = ? AND revoked_at IS NULL AND token_hash <> ?")) {
            ps.setInt(1, userId);
            ps.setString(2, keepTokenHash == null ? "" : keepTokenHash);
            return ps.executeUpdate();
        }
    }

    private static List<Device> devices(PreparedStatement ps) throws SQLException {
        List<Device> devices = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                java.sql.Timestamp created = rs.getTimestamp("created_at");
                devices.add(new Device(rs.getInt("session_id"), rs.getInt("user_id"), rs.getString("user_agent"),
                        rs.getString("ip_address"), rs.getBoolean("remembered"), rs.getLong("minutes_ago"),
                        created == null ? null : created.toLocalDateTime(), rs.getBoolean("revoked")));
            }
        }
        return devices;
    }

    // ---------- two-step login ----------

    /** The secret of an account with two-step login on, or null when it is off. */
    public String findTotpSecret(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT totp_secret FROM users WHERE user_id = ? AND totp_enabled_at IS NOT NULL")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** Turns two-step login on with this secret; step is the code just used, so it cannot be used again. */
    public boolean enableTotp(Connection con, int userId, String secret, long step) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE users SET totp_secret = ?, totp_enabled_at = NOW(),"
                + " totp_last_step = ? WHERE user_id = ? AND totp_enabled_at IS NULL")) {
            ps.setString(1, secret);
            ps.setLong(2, step);
            ps.setInt(3, userId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Turns two-step login off and deletes the recovery codes. */
    public void disableTotp(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE users SET totp_secret = NULL, totp_enabled_at = NULL,"
                + " totp_last_step = NULL WHERE user_id = ?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
        deleteCodes(con, userId);
    }

    /**
     * Uses up the code of this step. Returns false if a code of this step or a later one was used already:
     * then the code was seen before, perhaps by someone else, and is refused. Atomic, so two requests with
     * the same code cannot both succeed.
     */
    public boolean useStep(Connection con, int userId, long step) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE users SET totp_last_step = ? WHERE user_id = ?"
                + " AND totp_enabled_at IS NOT NULL AND (totp_last_step IS NULL OR totp_last_step < ?)")) {
            ps.setLong(1, step);
            ps.setInt(2, userId);
            ps.setLong(3, step);
            return ps.executeUpdate() == 1;
        }
    }

    /** Replaces the recovery codes of the account with these hashes. */
    public void replaceCodes(Connection con, int userId, List<String> codeHashes) throws SQLException {
        deleteCodes(con, userId);
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO user_recovery_codes (user_id, code_hash) VALUES (?, ?)")) {
            for (String hash : codeHashes) {
                ps.setInt(1, userId);
                ps.setString(2, hash);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Uses up one recovery code. Returns false if it is wrong or was used before. */
    public boolean useCode(Connection con, int userId, String codeHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE user_recovery_codes SET used_at = NOW()"
                + " WHERE user_id = ? AND code_hash = ? AND used_at IS NULL")) {
            ps.setInt(1, userId);
            ps.setString(2, codeHash);
            return ps.executeUpdate() == 1;
        }
    }

    /** How many recovery codes are left. */
    public int countCodes(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM user_recovery_codes WHERE user_id = ? AND used_at IS NULL")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static void deleteCodes(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM user_recovery_codes WHERE user_id = ?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    // ---------- changing the email address ----------

    /** The result of opening an email change link. */
    public enum EmailChange { CHANGED, INVALID, TAKEN }

    /** The new address that waits for its link to be opened, or null. Expired requests count as none. */
    public String findPendingEmail(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT pending_email FROM users WHERE user_id = ?"
                + " AND email_token_expires > UTC_TIMESTAMP()")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /**
     * Stores the new address and the hash of its link's token. Returns false if a link was sent less than
     * pauseMinutes ago, so nobody can flood an inbox.
     */
    public boolean startEmailChange(Connection con, int userId, String newEmail, String tokenHash, int validMinutes,
            int pauseMinutes) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE users SET pending_email = ?, email_token_hash = ?,"
                + " email_token_expires = UTC_TIMESTAMP() + INTERVAL ? MINUTE WHERE user_id = ? AND account_status = 'Active'"
                + " AND (email_token_expires IS NULL OR email_token_expires <= UTC_TIMESTAMP() + INTERVAL ? MINUTE)")) {
            ps.setString(1, newEmail);
            ps.setString(2, tokenHash);
            ps.setInt(3, validMinutes);
            ps.setInt(4, userId);
            ps.setInt(5, validMinutes - pauseMinutes);
            return ps.executeUpdate() == 1;
        }
    }

    /** Forgets the waiting change: its link stops working. */
    public void cancelEmailChange(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE users SET pending_email = NULL,"
                + " email_token_hash = NULL, email_token_expires = NULL WHERE user_id = ?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    /** The account whose change link has this token hash, with its old and new address. */
    public record EmailChangeTarget(int userId, String oldEmail, String newEmail) {
    }

    /** Locks and returns the account of an unexpired change link, or null. Call in a transaction. */
    public EmailChangeTarget lockEmailChange(Connection con, String tokenHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT user_id, email, pending_email FROM users"
                + " WHERE email_token_hash = ? AND email_token_expires > UTC_TIMESTAMP() AND account_status = 'Active'"
                + " AND pending_email IS NOT NULL FOR UPDATE")) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new EmailChangeTarget(rs.getInt(1), rs.getString(2), rs.getString(3)) : null;
            }
        }
    }

    /**
     * Makes the waiting address the account's address, verified, and uses up the link. Returns TAKEN if
     * another account registered the address meanwhile; the unique key on users.email decides.
     */
    public EmailChange finishEmailChange(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE users SET email = pending_email,"
                + " email_verified_at = NOW(), pending_email = NULL, email_token_hash = NULL, email_token_expires = NULL,"
                + " verify_token_hash = NULL, verify_expires = NULL WHERE user_id = ? AND pending_email IS NOT NULL")) {
            ps.setInt(1, userId);
            return ps.executeUpdate() == 1 ? EmailChange.CHANGED : EmailChange.INVALID;
        } catch (SQLIntegrityConstraintViolationException e) {
            return EmailChange.TAKEN;
        }
    }

    private static String cut(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }
}
