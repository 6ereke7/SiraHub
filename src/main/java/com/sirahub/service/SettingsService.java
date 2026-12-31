package com.sirahub.service;

import com.sirahub.dao.SettingsDAO;
import com.sirahub.dao.UserDAO;
import com.sirahub.model.User;
import com.sirahub.model.UserSettings;
import com.sirahub.util.DBConnection;
import com.sirahub.util.PasswordUtil;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;

/**
 * The Settings pages: the member's choices (user_settings), name and phone,
 * and hibernation. Closing an account is in AccountClosureService, the email
 * verification in EmailVerificationService.
 */
public class SettingsService {

    private final SettingsDAO settingsDAO = new SettingsDAO();
    private final UserDAO userDAO = new UserDAO();

    /** The member's choices, or the defaults. */
    public UserSettings load(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return settingsDAO.find(con, userId);
        }
    }

    public void save(UserSettings settings) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            settingsDAO.save(con, settings);
        }
    }

    /** The account with name, email and phone, for the forms. */
    public User account(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            User user = userDAO.findById(con, userId);
            if (user != null) {
                user.setPasswordHash(null);
            }
            return user;
        }
    }

    /**
     * Changes the name and phone number. The name is what every page and
     * every other member shows.
     *
     * @return the stored name
     */
    public String saveName(int userId, Map<String, String> input) throws ValidationException, SQLException {
        FormInput form = new FormInput(Map.of(
                "fullName", AuthService.normalizeName(input.get("fullName")),
                "phone", input.getOrDefault("phone", "")));
        String fullName = form.line("fullName", AuthService.MAX_NAME_LENGTH, true);
        String phone = form.line("phone", 20, false);
        if (phone != null && !CompanyService.PHONE.matcher(phone).matches()) {
            form.error("phone", "error.phone");
        }
        form.throwIfInvalid();
        try (Connection con = DBConnection.getConnection()) {
            userDAO.updateContact(con, userId, fullName, phone);
        }
        return fullName;
    }

    /**
     * Hides the account from everyone until the member signs in again with the
     * password. The caller signs the member out.
     */
    public void hibernate(int userId, String password) throws ValidationException, SQLException {
        checkPassword(userId, password);
        try (Connection con = DBConnection.getConnection()) {
            userDAO.hibernate(con, userId);
        }
    }

    /** The current password, asked again before a big change. */
    static void checkPassword(int userId, String password) throws ValidationException, SQLException {
        if (password == null || password.isEmpty()) {
            throw new ValidationException(Map.of("password", "error.currentPassword.required"));
        }
        User user;
        try (Connection con = DBConnection.getConnection()) {
            user = new UserDAO().findById(con, userId);
        }
        if (user == null || !PasswordUtil.matches(password, user.getPasswordHash())) {
            throw new ValidationException(Map.of("password", "error.currentPassword.wrong"));
        }
    }

    private final com.sirahub.dao.NotificationSettingsDAO notificationSettingsDAO =
            new com.sirahub.dao.NotificationSettingsDAO();

    /** Settings > Notifications: the member's choice for every type (defaults filled in). */
    public Map<String, com.sirahub.dao.NotificationSettingsDAO.Choice> notificationChoices(int userId)
            throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            Map<String, com.sirahub.dao.NotificationSettingsDAO.Choice> saved =
                    notificationSettingsDAO.findAll(con, userId);
            Map<String, com.sirahub.dao.NotificationSettingsDAO.Choice> all = new java.util.LinkedHashMap<>();
            for (com.sirahub.model.NotificationTypes.Category c : com.sirahub.model.NotificationTypes.CATEGORIES) {
                for (String type : c.types()) {
                    all.put(type, saved.getOrDefault(type, com.sirahub.dao.NotificationSettingsDAO.Choice.DEFAULT));
                }
            }
            return all;
        }
    }

    /**
     * Saves the choices of one page of Settings > Notifications. Recruitment
     * news (jobs) is always shown in SiraHub; only its email can be turned on.
     */
    public void saveNotificationChoices(int userId, com.sirahub.model.NotificationTypes.Category category,
            java.util.Set<String> inApp, java.util.Set<String> email) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                for (String type : category.types()) {
                    boolean shown = com.sirahub.model.NotificationTypes.JOBS.equals(type) || inApp.contains(type);
                    notificationSettingsDAO.save(con, userId, type,
                            new com.sirahub.dao.NotificationSettingsDAO.Choice(shown, email.contains(type)));
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }
}
