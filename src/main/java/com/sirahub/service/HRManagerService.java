package com.sirahub.service;

import com.sirahub.dao.UserDAO;
import com.sirahub.model.AccountStatus;
import com.sirahub.model.Role;
import com.sirahub.model.User;
import com.sirahub.util.DBConnection;
import com.sirahub.util.PasswordUtil;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.text.MessageFormat;
import com.sirahub.util.AppSettings;

/**
 * The HR Manager accounts of one company, managed by its Employer (FR-22).
 * The company always comes from the Employer's own session.
 */
public class HRManagerService {

    private static final Logger LOG = Logger.getLogger(HRManagerService.class.getName());

    private final UserDAO userDAO = new UserDAO();
    private final MailService mailService = new MailService();

    /** Returns the HR Managers of this company by name, without their password hashes. */
    public List<User> find(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return userDAO.findHrManagers(con, companyId);
        }
    }

    /** How long an invitation link works. */
    public static final int INVITE_HOURS = 72;

    /**
     * The result of an invitation.
     *
     * @param link    the activation link; the Employer sees it only if it could not be emailed
     * @param emailed true if the email reached the mail server
     */
    public record Invitation(int userId, String link, boolean emailed) {
    }

    /**
     * Adds an HR Manager to this company and invites them (FR-22). The account
     * cannot be used until the person opens the link and chooses a password:
     * nobody else ever knows it. The link works once, for INVITE_HOURS.
     *
     * @param inviter  the Employer's name, for the email
     * @param siteUrl  the address of SiraHub, used if site.url is not set
     * @param lang     language of the email
     */
    public Invitation invite(int companyId, String companyName, String inviter, Map<String, String> input,
            String siteUrl, String lang) throws ValidationException, SQLException {
        Map<String, String> errors = new LinkedHashMap<>();
        FormInput form = new FormInput(input);
        String name = form.line("fullName", AuthService.MAX_NAME_LENGTH, true);
        try {
            form.throwIfInvalid();
        } catch (ValidationException e) {
            errors.putAll(e.getFieldErrors());
        }
        String email = AuthService.normalizeEmail(input.get("email"));
        AuthService.checkEmail(errors, email);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        // Not a BCrypt hash, so no password can match it until the person sets their own.
        user.setPasswordHash(UserDAO.INVITED_PREFIX + PasswordResetService.newToken());
        user.setRole(Role.HR_MANAGER);
        user.setCompanyId(companyId);
        user.setAccountStatus(AccountStatus.ACTIVE);
        String token = PasswordResetService.newToken();
        int userId;
        try (Connection con = DBConnection.getConnection()) {
            if (userDAO.existsByEmail(con, email)) {
                throw new ValidationException(Map.of("email", AuthService.DUPLICATE_EMAIL_MESSAGE));
            }
            con.setAutoCommit(false);
            try {
                userId = userDAO.insert(con, user);
                userDAO.startInvite(con, companyId, userId, PasswordResetService.hash(token), INVITE_HOURS * 60);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            // Somebody else used the same email in this moment: the UNIQUE key stopped the insert.
            throw new ValidationException(Map.of("email", AuthService.DUPLICATE_EMAIL_MESSAGE));
        }
        return deliver(userId, name, email, companyName, inviter, token, siteUrl, lang);
    }

    /**
     * Sends a new invitation to an HR Manager of this company who has not
     * chosen a password yet. The earlier link stops working.
     *
     * @return null if this is not such an account of the company
     */
    public Invitation resend(int companyId, String companyName, String inviter, int userId, String siteUrl,
            String lang) throws SQLException {
        String token = PasswordResetService.newToken();
        User found = null;
        try (Connection con = DBConnection.getConnection()) {
            if (userDAO.startInvite(con, companyId, userId, PasswordResetService.hash(token), INVITE_HOURS * 60)) {
                found = userDAO.findHrManagers(con, companyId).stream()
                        .filter(u -> u.getUserId() == userId).findFirst().orElse(null);
            }
        }
        return found == null ? null
                : deliver(userId, found.getFullName(), found.getEmail(), companyName, inviter, token, siteUrl, lang);
    }

    /** Returns name, email and company of a working invitation link, or null. */
    public String[] findInvite(String token) throws SQLException {
        if (token == null || token.isEmpty()) {
            return null;
        }
        try (Connection con = DBConnection.getConnection()) {
            return userDAO.findInvite(con, PasswordResetService.hash(token));
        }
    }

    /**
     * Stores the password the invited person chose; the link is used up.
     *
     * @return false if the link has expired or was used already
     */
    public boolean activate(String token, String password, String confirmPassword)
            throws ValidationException, SQLException {
        if (findInvite(token) == null) {
            return false;
        }
        Map<String, String> errors = new LinkedHashMap<>();
        AuthService.checkNewPassword(errors, password, confirmPassword);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        String passwordHash = PasswordUtil.hash(password);
        try (Connection con = DBConnection.getConnection()) {
            int userId = 0;
            try (java.sql.PreparedStatement ps = con.prepareStatement(
                    "SELECT user_id FROM users WHERE reset_token_hash = ?")) {
                ps.setString(1, PasswordResetService.hash(token));
                try (java.sql.ResultSet rs = ps.executeQuery()) {
                    userId = rs.next() ? rs.getInt(1) : 0;
                }
            }
            boolean done = userDAO.finishInvite(con, PasswordResetService.hash(token), passwordHash);
            if (done) {
                AccountEvents.record(con, userId, "activated");
            }
            return done;
        }
    }

    private Invitation deliver(int userId, String name, String email, String companyName, String inviter,
            String token, String siteUrl, String lang) {
        String base = AppSettings.get("site.url").isEmpty() ? siteUrl : AppSettings.get("site.url");
        String link = base.replaceAll("/+$", "") + "/activate?token=" + token;
        boolean emailed = false;
        if (mailService.isConfigured()) {
            ResourceBundle messages = ResourceBundle.getBundle("i18n.messages", Locale.of(lang));
            String text = MessageFormat.format(messages.getString("hrm.mail.text"),
                    name, inviter, companyName, link, String.valueOf(INVITE_HOURS));
            try (MailService.Connection mail = mailService.connect()) {
                mail.send(email, MessageFormat.format(messages.getString("hrm.mail.subject"), companyName), text);
                emailed = true;
                LOG.info("HR Manager invitation emailed, user_id=" + userId);
            } catch (MailException e) {
                LOG.log(Level.WARNING, "HR Manager invitation could not be emailed, user_id=" + userId
                        + ". The Employer is shown the link instead.", e);
            }
        }
        return new Invitation(userId, link, emailed);
    }

    /**
     * Deactivates or reactivates an HR Manager of this company. An account
     * that the Admin has blocked stays blocked.
     *
     * @return false if nothing was changed
     */
    public boolean setActive(int companyId, int userId, boolean active) throws SQLException {
        AccountStatus from = active ? AccountStatus.INACTIVE : AccountStatus.ACTIVE;
        AccountStatus to = active ? AccountStatus.ACTIVE : AccountStatus.INACTIVE;
        try (Connection con = DBConnection.getConnection()) {
            return userDAO.changeHrManagerStatus(con, companyId, userId, from, to);
        }
    }
}
