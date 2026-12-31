package com.sirahub.service;

import com.sirahub.dao.UserDAO;
import com.sirahub.model.AccountStatus;
import com.sirahub.model.User;
import com.sirahub.util.AppSettings;
import com.sirahub.util.DBConnection;
import com.sirahub.util.PasswordUtil;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Password reset with an emailed link (FR-04). The link contains a random
 * token, works once and expires. The database keeps only a hash of the token,
 * so nobody can use a link by reading the database.
 */
public class PasswordResetService {

    /** How long a link works. */
    public static final int LINK_MINUTES = 30;

    /** One account gets at most one email in this time. */
    private static final int MINUTES_BETWEEN_EMAILS = 2;

    private static final Logger LOG = Logger.getLogger(PasswordResetService.class.getName());
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserDAO userDAO = new UserDAO();
    private final com.sirahub.dao.SettingsDAO settingsDAO = new com.sirahub.dao.SettingsDAO();
    private final MailService mailService = new MailService();

    /** True if SiraHub can send the email: the mail server and the site's own address are set. */
    public boolean isAvailable() {
        return mailService.isConfigured() && !AppSettings.get("site.url").isEmpty();
    }

    /**
     * Sends a link to the account with this email address. The caller gets the
     * same answer whether or not there is such an account. A deactivated or
     * blocked account gets no link.
     *
     * @throws ValidationException if the text is not an email address
     * @throws MailException if the mail server does not work; nothing was sent
     */
    public void sendLink(String email, String lang) throws ValidationException, MailException, SQLException {
        String cleanEmail = AuthService.normalizeEmail(email);
        Map<String, String> errors = new LinkedHashMap<>();
        AuthService.checkEmail(errors, cleanEmail);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        MailService.Connection mail = mailService.connect();
        String token = newToken();
        User user = null;
        String mailLanguage = lang;
        try (Connection con = DBConnection.getConnection()) {
            User found = userDAO.findByEmail(con, cleanEmail);
            if (found != null && found.getAccountStatus() == AccountStatus.ACTIVE
                    && userDAO.startReset(con, found.getUserId(), hash(token), LINK_MINUTES, MINUTES_BETWEEN_EMAILS)) {
                user = found;
                // Settings > Email language, if the member chose one.
                String chosen = settingsDAO.find(con, found.getUserId()).getEmailLanguage();
                if (chosen != null) {
                    mailLanguage = chosen;
                }
            }
        } finally {
            if (user == null) {
                mail.close();
            }
        }
        if (user != null) {
            // In the background: waiting here would show that the account exists.
            // The address comes from the settings, because the request's own Host header can be forged.
            User account = user;
            String link = AppSettings.get("site.url").replaceAll("/+$", "") + "/reset-password?token=" + token;
            String sendLanguage = mailLanguage;
            Thread.startVirtualThread(() -> send(mail, account, link, sendLanguage));
        }
    }

    /** True if the link with this token can still be used. */
    public boolean isUsable(String token) throws SQLException {
        if (token == null || token.isEmpty()) {
            return false;
        }
        try (Connection con = DBConnection.getConnection()) {
            return userDAO.hasReset(con, hash(token));
        }
    }

    /**
     * Stores the new password and uses up the link.
     *
     * @return false if the link has expired or was used already
     */
    public boolean reset(String token, String password, String confirmPassword)
            throws ValidationException, SQLException {

        if (!isUsable(token)) {
            return false;
        }
        Map<String, String> errors = new LinkedHashMap<>();
        AuthService.checkNewPassword(errors, password, confirmPassword);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        String passwordHash = PasswordUtil.hash(password);
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int userId = 0;
                try (java.sql.PreparedStatement ps = con.prepareStatement(
                        "SELECT user_id FROM users WHERE reset_token_hash = ? FOR UPDATE")) {
                    ps.setString(1, hash(token));
                    try (java.sql.ResultSet rs = ps.executeQuery()) {
                        userId = rs.next() ? rs.getInt(1) : 0;
                    }
                }
                boolean done = userDAO.finishReset(con, hash(token), passwordHash);
                if (done) {
                    // Whoever knew the old password is signed out everywhere.
                    new com.sirahub.dao.SecurityDAO().revokeOthers(con, userId, null);
                    AccountEvents.record(con, userId, "password.reset");
                }
                con.commit();
                return done;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    private void send(MailService.Connection mail, User user, String link, String lang) {
        ResourceBundle messages = ResourceBundle.getBundle("i18n.messages", Locale.of(lang));
        String text = MessageFormat.format(messages.getString("reset.mail.text"),
                user.getFullName(), link, String.valueOf(LINK_MINUTES));
        try (mail) {
            mail.send(user.getEmail(), messages.getString("reset.mail.subject"), text);
            LOG.info("Password reset email sent, user_id=" + user.getUserId());
        } catch (MailException e) {
            LOG.log(Level.SEVERE, "Password reset email not sent, user_id=" + user.getUserId(), e);
            cancel(user);
        }
    }

    /** Removes the token nobody received, so the user can try again at once. */
    private void cancel(User user) {
        try (Connection con = DBConnection.getConnection()) {
            userDAO.cancelReset(con, user.getUserId());
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Could not remove the unused reset token, user_id=" + user.getUserId(), e);
        }
    }

    /** A random link token (also used by HR Manager invitations). */
    static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** SHA-256 is enough here: unlike a password, the token is random and long. */
    static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available.", e);
        }
    }
}
