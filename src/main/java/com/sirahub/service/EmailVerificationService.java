package com.sirahub.service;

import com.sirahub.dao.SettingsDAO;
import com.sirahub.dao.UserDAO;
import com.sirahub.model.User;
import com.sirahub.util.AppSettings;
import com.sirahub.util.DBConnection;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Settings > Verifications: proves that the member can read the email address
 * of the account. Works like the password reset link: a random token in the
 * email, only its SHA-256 hash in the database, usable once and for a while.
 */
public class EmailVerificationService {

    /** How long a link works. */
    public static final int LINK_HOURS = 24;
    /** One account gets at most one email in this time. */
    private static final int MINUTES_BETWEEN_EMAILS = 2;

    private static final Logger LOG = Logger.getLogger(EmailVerificationService.class.getName());
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserDAO userDAO = new UserDAO();
    private final SettingsDAO settingsDAO = new SettingsDAO();
    private final MailService mailService = new MailService();

    /** What happened to a request for a link. */
    public enum Outcome { SENT, ALREADY_VERIFIED, TOO_SOON }

    /** True if SiraHub can send the email: the mail server and the site's own address are set. */
    public boolean isAvailable() {
        return mailService.isConfigured() && !AppSettings.get("site.url").isEmpty();
    }

    /**
     * Sends a verification link to the account's own address, in the member's
     * email language or else the language of the page.
     *
     * @throws MailException if the mail server cannot be reached; nothing was sent
     */
    public Outcome sendLink(int userId, String pageLanguage) throws MailException, SQLException {
        User user;
        String lang;
        try (Connection con = DBConnection.getConnection()) {
            user = userDAO.findById(con, userId);
            if (user == null || user.isEmailVerified()) {
                return Outcome.ALREADY_VERIFIED;
            }
            String chosen = settingsDAO.find(con, userId).getEmailLanguage();
            lang = chosen != null ? chosen : pageLanguage;
        }
        MailService.Connection mail = mailService.connect();
        String token = newToken();
        boolean stored;
        try (Connection con = DBConnection.getConnection()) {
            stored = userDAO.startVerify(con, userId, hash(token), LINK_HOURS * 60, MINUTES_BETWEEN_EMAILS);
        } catch (SQLException e) {
            mail.close();
            throw e;
        }
        if (!stored) {
            mail.close();
            return Outcome.TOO_SOON;
        }
        String link = AppSettings.get("site.url").replaceAll("/+$", "") + "/verify-email?token=" + token;
        ResourceBundle messages = ResourceBundle.getBundle("i18n.messages", Locale.of(lang));
        String text = MessageFormat.format(messages.getString("verify.mail.text"),
                user.getFullName(), link, String.valueOf(LINK_HOURS));
        try (mail) {
            mail.send(user.getEmail(), messages.getString("verify.mail.subject"), text);
            LOG.info("Verification email sent, user_id=" + userId);
        } catch (MailException e) {
            cancel(userId);
            throw e;
        }
        return Outcome.SENT;
    }

    /** Marks the address verified. Returns false if the link expired or was used. */
    public boolean verify(String token) throws SQLException {
        if (token == null || token.isEmpty() || token.length() > 100) {
            return false;
        }
        try (Connection con = DBConnection.getConnection()) {
            return userDAO.finishVerify(con, hash(token));
        }
    }

    /** Removes the token nobody received, so the member can try again at once. */
    private void cancel(int userId) {
        try (Connection con = DBConnection.getConnection()) {
            userDAO.cancelVerify(con, userId);
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Could not remove the unused verification token, user_id=" + userId, e);
        }
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available.", e);
        }
    }
}
