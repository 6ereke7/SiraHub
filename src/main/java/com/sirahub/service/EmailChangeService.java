package com.sirahub.service;

import com.sirahub.dao.SecurityDAO;
import com.sirahub.dao.SecurityDAO.EmailChange;
import com.sirahub.dao.SecurityDAO.EmailChangeTarget;
import com.sirahub.dao.SettingsDAO;
import com.sirahub.dao.UserDAO;
import com.sirahub.model.User;
import com.sirahub.util.AppSettings;
import com.sirahub.util.DBConnection;
import com.sirahub.util.Tokens;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Settings > Security > Email address. The new address becomes the account's
 * address only when the link sent to it is opened, which proves the member can
 * read it. The old address gets a short notice, so a stranger with the password
 * cannot take the account over unnoticed. Works like email verification: a
 * random token in the email, only its SHA-256 hash in the database, usable once.
 */
public class EmailChangeService {

    /** How long a link works. */
    public static final int LINK_HOURS = 24;
    /** One account gets at most one email in this time. */
    private static final int MINUTES_BETWEEN_EMAILS = 2;

    private static final Logger LOG = Logger.getLogger(EmailChangeService.class.getName());

    private final SecurityDAO securityDAO = new SecurityDAO();
    private final UserDAO userDAO = new UserDAO();
    private final SettingsDAO settingsDAO = new SettingsDAO();
    private final MailService mailService = new MailService();

    /** What happened to a request. */
    public enum Outcome { SENT, TOO_SOON }

    /** True if SiraHub can send the email: the mail server and the site's own address are set. */
    public boolean isAvailable() {
        return mailService.isConfigured() && !AppSettings.get("site.url").isEmpty();
    }

    /** The new address waiting for its link to be opened, or null. */
    public String pending(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return securityDAO.findPendingEmail(con, userId);
        }
    }

    /**
     * Checks the new address and the password, then sends the link to the new address.
     *
     * @throws ValidationException with "email" or "password" when the input is not accepted
     * @throws MailException if the mail server cannot be reached; nothing was changed
     */
    public Outcome request(int userId, String newEmail, String password, String pageLanguage)
            throws ValidationException, MailException, SQLException {
        String email = AuthService.normalizeEmail(newEmail);
        Map<String, String> errors = new LinkedHashMap<>();
        AuthService.checkEmail(errors, email);
        User user;
        String lang;
        try (Connection con = DBConnection.getConnection()) {
            user = userDAO.findById(con, userId);
            if (errors.isEmpty() && email.equalsIgnoreCase(user.getEmail())) {
                errors.put("email", "error.email.same");
            } else if (errors.isEmpty() && userDAO.existsByEmail(con, email)) {
                errors.put("email", "error.email.duplicate");
            }
            String chosen = settingsDAO.find(con, userId).getEmailLanguage();
            lang = chosen != null ? chosen : pageLanguage;
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        SettingsService.checkPassword(userId, password);

        MailService.Connection mail = mailService.connect();
        String token = Tokens.newToken();
        boolean stored;
        try (Connection con = DBConnection.getConnection()) {
            stored = securityDAO.startEmailChange(con, userId, email, Tokens.hash(token), LINK_HOURS * 60,
                    MINUTES_BETWEEN_EMAILS);
        } catch (SQLException e) {
            mail.close();
            throw e;
        }
        if (!stored) {
            mail.close();
            return Outcome.TOO_SOON;
        }
        ResourceBundle messages = ResourceBundle.getBundle("i18n.messages", Locale.of(lang));
        String link = AppSettings.get("site.url").replaceAll("/+$", "") + "/confirm-email?token=" + token;
        try (mail) {
            mail.send(email, messages.getString("email.change.mail.subject"),
                    MessageFormat.format(messages.getString("email.change.mail.text"), user.getFullName(), link,
                            String.valueOf(LINK_HOURS)));
            LOG.info("Email change link sent, user_id=" + userId);
            try {
                mail.send(user.getEmail(), messages.getString("email.change.notice.subject"),
                        MessageFormat.format(messages.getString("email.change.notice.text"), user.getFullName(), email));
            } catch (MailException e) {
                // The change itself still needs the link; the notice is only a courtesy.
                LOG.log(Level.WARNING, "Email change notice to the old address not sent, user_id=" + userId, e);
            }
        } catch (MailException e) {
            cancel(userId);
            throw e;
        }
        return Outcome.SENT;
    }

    /** Forgets the waiting change; its link stops working. */
    public void cancel(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            securityDAO.cancelEmailChange(con, userId);
        }
    }

    /** Opens a link: the new address becomes the account's address. */
    public EmailChange confirm(String token) throws SQLException {
        if (token == null || token.isEmpty() || token.length() > 100) {
            return EmailChange.INVALID;
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                EmailChangeTarget target = securityDAO.lockEmailChange(con, Tokens.hash(token));
                EmailChange result = target == null ? EmailChange.INVALID : securityDAO.finishEmailChange(con, target.userId());
                if (result == EmailChange.TAKEN) {
                    securityDAO.cancelEmailChange(con, target.userId());
                }
                con.commit();
                if (result == EmailChange.CHANGED) {
                    LOG.info("Email address changed, user_id=" + target.userId());
                    AccountEvents.record(target.userId(), "email.changed");
                }
                return result;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }
}
