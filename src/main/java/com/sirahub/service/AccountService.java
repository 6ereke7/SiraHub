package com.sirahub.service;

import com.sirahub.dao.UserDAO;
import com.sirahub.model.User;
import com.sirahub.util.DBConnection;
import com.sirahub.util.PasswordUtil;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/** What every signed-in user can do with their own account (FR-07). */
public class AccountService {

    private final UserDAO userDAO = new UserDAO();

    /** Changes the password of a user who knows the current one. */
    public void changePassword(int userId, String currentPassword, String password, String confirmPassword)
            throws ValidationException, SQLException {
        Map<String, String> errors = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection()) {
            User user = userDAO.findById(con, userId);
            if (currentPassword == null || currentPassword.isEmpty()) {
                errors.put("currentPassword", "error.currentPassword.required");
            } else if (!PasswordUtil.matches(currentPassword, user.getPasswordHash())) {
                errors.put("currentPassword", "error.currentPassword.wrong");
            }
            AuthService.checkNewPassword(errors, password, confirmPassword);
            if (errors.isEmpty() && password.equals(currentPassword)) {
                errors.put("password", "error.password.same");
            }
            if (!errors.isEmpty()) {
                throw new ValidationException(errors);
            }
            userDAO.changePassword(con, userId, PasswordUtil.hash(password));
        }
    }
}
