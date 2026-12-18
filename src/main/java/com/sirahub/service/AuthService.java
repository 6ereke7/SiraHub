package com.sirahub.service;

import com.sirahub.dao.SeekerProfileDAO;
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
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Account business rules. For now it handles Job Seeker registration
 * (FR-01, FR-05, FR-06). Login, logout and Employer registration come later.
 */
public class AuthService {

    // The limits below are also written in the messages in src/main/resources/i18n.

    /** Column sizes from db/schema.sql. */
    static final int MAX_NAME_LENGTH = 100;
    static final int MAX_EMAIL_LENGTH = 100;

    /**
     * Minimum password length. Provisional: the team has not yet agreed the
     * password rules (open question U13).
     */
    static final int MIN_PASSWORD_LENGTH = 8;

    /** A practical email check: something@domain.tld, with no spaces. */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    /** Control characters, which have no place in a name. */
    private static final Pattern CONTROL_CHARS = Pattern.compile("\\p{Cntrl}");

    static final String DUPLICATE_EMAIL_MESSAGE = "error.email.duplicate";

    private final UserDAO userDAO;
    private final SeekerProfileDAO seekerProfileDAO;

    public AuthService() {
        this(new UserDAO(), new SeekerProfileDAO());
    }

    AuthService(UserDAO userDAO, SeekerProfileDAO seekerProfileDAO) {
        this.userDAO = userDAO;
        this.seekerProfileDAO = seekerProfileDAO;
    }

    /**
     * Registers a new Job Seeker. The role is always Job Seeker: it never
     * comes from the request (FR-06).
     *
     * The user row and the empty seeker profile are created in one
     * transaction, so either both exist or neither does.
     *
     * @return the new user, without the password hash
     * @throws ValidationException if any field is invalid or the email is taken
     * @throws SQLException if the database fails
     */
    public User registerJobSeeker(String fullName, String email, String password, String confirmPassword)
            throws ValidationException, SQLException {

        String cleanName = normalizeName(fullName);
        String cleanEmail = normalizeEmail(email);
        validateRegistration(cleanName, cleanEmail, password, confirmPassword);

        User user = new User();
        user.setFullName(cleanName);
        user.setEmail(cleanEmail);
        user.setPasswordHash(PasswordUtil.hash(password));
        user.setRole(Role.JOB_SEEKER);
        user.setAccountStatus(AccountStatus.ACTIVE);

        try (Connection con = DBConnection.getConnection()) {
            boolean previousAutoCommit = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                if (userDAO.existsByEmail(con, cleanEmail)) {
                    con.rollback();
                    throw duplicateEmail();
                }
                int userId = userDAO.insert(con, user);
                seekerProfileDAO.createEmpty(con, userId);
                con.commit();
            } catch (SQLIntegrityConstraintViolationException e) {
                // Another request registered the same email in the meantime:
                // the UNIQUE key on users.email stopped the second insert.
                con.rollback();
                throw duplicateEmail();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(previousAutoCommit);
            }
        }

        user.setPasswordHash(null);
        return user;
    }

    /** Checks every field and reports all problems at once (NFR-08). */
    private void validateRegistration(String fullName, String email, String password, String confirmPassword)
            throws ValidationException {

        Map<String, String> errors = new LinkedHashMap<>();

        if (fullName.isEmpty()) {
            errors.put("fullName", "error.fullName.required");
        } else if (fullName.codePointCount(0, fullName.length()) > MAX_NAME_LENGTH) {
            errors.put("fullName", "error.fullName.tooLong");
        } else if (CONTROL_CHARS.matcher(fullName).find()) {
            errors.put("fullName", "error.fullName.characters");
        }

        if (email.isEmpty()) {
            errors.put("email", "error.email.required");
        } else if (email.length() > MAX_EMAIL_LENGTH) {
            errors.put("email", "error.email.tooLong");
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            errors.put("email", "error.email.invalid");
        }

        if (password == null || password.isEmpty()) {
            errors.put("password", "error.password.required");
        } else if (password.codePointCount(0, password.length()) < MIN_PASSWORD_LENGTH) {
            errors.put("password", "error.password.tooShort");
        } else if (PasswordUtil.utf8Length(password) > PasswordUtil.MAX_BYTES) {
            errors.put("password", "error.password.tooLong");
        }

        if (confirmPassword == null || confirmPassword.isEmpty()) {
            errors.put("confirmPassword", "error.confirmPassword.required");
        } else if (password != null && !password.equals(confirmPassword)) {
            errors.put("confirmPassword", "error.confirmPassword.different");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    /** Trims the name and turns runs of spaces into one space. */
    static String normalizeName(String fullName) {
        if (fullName == null) {
            return "";
        }
        return fullName.strip().replaceAll("\\s+", " ");
    }

    /** Trims the email and lowercases it, so one address has one form. */
    static String normalizeEmail(String email) {
        if (email == null) {
            return "";
        }
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static ValidationException duplicateEmail() {
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put("email", DUPLICATE_EMAIL_MESSAGE);
        return new ValidationException(errors);
    }
}
