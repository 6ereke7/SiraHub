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
import java.util.Map;

/**
 * The HR Manager accounts of one company, managed by its Employer (FR-22).
 * The company always comes from the Employer's own session.
 */
public class HRManagerService {

    private final UserDAO userDAO = new UserDAO();

    /** Returns the HR Managers of this company by name, without their password hashes. */
    public List<User> find(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return userDAO.findHrManagers(con, companyId);
        }
    }

    /**
     * Creates an HR Manager account for this company. It is active at once.
     * The Employer passes the first password on.
     *
     * @return the new user_id
     */
    public int create(int companyId, Map<String, String> input, String password, String confirmPassword)
            throws ValidationException, SQLException {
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
        AuthService.checkNewPassword(errors, password, confirmPassword);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPasswordHash(PasswordUtil.hash(password));
        user.setRole(Role.HR_MANAGER);
        user.setCompanyId(companyId);
        user.setAccountStatus(AccountStatus.ACTIVE);
        try (Connection con = DBConnection.getConnection()) {
            if (!userDAO.existsByEmail(con, email)) {
                return userDAO.insert(con, user);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            // Somebody else used the same email in this moment: the UNIQUE key stopped the insert.
        }
        throw new ValidationException(Map.of("email", AuthService.DUPLICATE_EMAIL_MESSAGE));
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
