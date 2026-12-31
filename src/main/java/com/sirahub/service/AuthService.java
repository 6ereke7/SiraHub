package com.sirahub.service;

import com.sirahub.dao.CompanyDAO;
import com.sirahub.dao.SeekerProfileDAO;
import com.sirahub.dao.UserDAO;
import com.sirahub.model.AccountStatus;
import com.sirahub.model.Registration;
import com.sirahub.model.Role;
import com.sirahub.model.SavedAccount;
import com.sirahub.model.User;
import com.sirahub.util.DBConnection;
import com.sirahub.util.PasswordUtil;
import com.sirahub.util.RememberMe;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Account business rules: login (FR-02, FR-09) and registration of Job Seekers
 * and Employers (FR-01, FR-05, FR-06).
 */
public class AuthService {

    // The limits below are also written in the messages in src/main/resources/i18n.

    /** Column sizes from db/schema.sql. */
    static final int MAX_NAME_LENGTH = 100;
    static final int MAX_EMAIL_LENGTH = 100;
    static final int MAX_COMPANY_LENGTH = 150;

    /** The only roles open to visitors (FR-06). */
    private static final Set<Role> PUBLIC_ROLES = Set.of(Role.JOB_SEEKER, Role.EMPLOYER);

    /**
     * Minimum password length. Provisional: the team has not yet agreed the
     * password rules (open question U13).
     */
    static final int MIN_PASSWORD_LENGTH = 8;

    /** A practical email check: something@domain.tld, with no spaces. */
    static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    /** Control characters, which have no place in a name. */
    private static final Pattern CONTROL_CHARS = Pattern.compile("\\p{Cntrl}");

    static final String DUPLICATE_EMAIL_MESSAGE = "error.email.duplicate";

    /** Field name for a login error that belongs to the whole form. */
    public static final String FORM = "form";

    /** Checked when the email is unknown, so the answer takes as long as for a real account. */
    private static final String UNKNOWN_USER_HASH = PasswordUtil.hash("unknown user");

    private final UserDAO userDAO;
    private final SeekerProfileDAO seekerProfileDAO;
    private final CompanyDAO companyDAO;

    public AuthService() {
        this(new UserDAO(), new SeekerProfileDAO(), new CompanyDAO());
    }

    AuthService(UserDAO userDAO, SeekerProfileDAO seekerProfileDAO, CompanyDAO companyDAO) {
        this.userDAO = userDAO;
        this.seekerProfileDAO = seekerProfileDAO;
        this.companyDAO = companyDAO;
    }

    /**
     * Registers a new Job Seeker or Employer. Every other role is refused
     * (FR-06). A new account is Active at once: only vacancies wait for the
     * Admin's approval.
     *
     * A Job Seeker gets an empty seeker profile, an Employer gets their
     * company. Everything is created in one transaction, so either all of it
     * exists or nothing does.
     *
     * @return the new user, without the password hash
     * @throws ValidationException if any field is invalid or the email is taken
     * @throws SQLException if the database fails
     */
    public User register(Registration form) throws ValidationException, SQLException {
        String cleanName = normalizeName(form.fullName());
        String cleanEmail = normalizeEmail(form.email());
        String cleanCompany = normalizeName(form.companyName());
        validateRegistration(form, cleanName, cleanEmail, cleanCompany);

        User user = new User();
        user.setFullName(cleanName);
        user.setEmail(cleanEmail);
        user.setPasswordHash(PasswordUtil.hash(form.password()));
        user.setRole(form.role());
        user.setAccountStatus(AccountStatus.ACTIVE);

        try (Connection con = DBConnection.getConnection()) {
            boolean previousAutoCommit = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                if (userDAO.existsByEmail(con, cleanEmail)) {
                    con.rollback();
                    throw duplicateEmail();
                }
                if (form.role() == Role.EMPLOYER) {
                    user.setCompanyId(companyDAO.insert(con, cleanCompany));
                }
                int userId = userDAO.insert(con, user);
                if (form.role() == Role.JOB_SEEKER) {
                    seekerProfileDAO.createEmpty(con, userId);
                }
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

    /**
     * Checks an email and password. An unknown email and a wrong password give
     * the same message. A deactivated or blocked account is only reported when
     * the password is right, so strangers learn nothing about an account.
     *
     * @return the user, with the password hash, which {@link RememberMe} needs
     * @throws ValidationException if login is refused; the key {@link #FORM}
     *         holds an error that belongs to no single field
     * @throws SQLException if the database fails
     */
    public User login(String email, String password) throws ValidationException, SQLException {
        String cleanEmail = normalizeEmail(email);
        Map<String, String> errors = new LinkedHashMap<>();
        if (cleanEmail.isEmpty()) {
            errors.put("email", "error.email.required");
        }
        if (password == null || password.isEmpty()) {
            errors.put("password", "error.password.required");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }

        User user = null;
        // No account can have a longer email or password, so there is nothing to look up.
        if (cleanEmail.length() <= MAX_EMAIL_LENGTH
                && PasswordUtil.utf8Length(password) <= PasswordUtil.MAX_BYTES) {
            try (Connection con = DBConnection.getConnection()) {
                user = userDAO.findByEmail(con, cleanEmail);
            }
        }
        boolean passwordMatches = PasswordUtil.matches(password,
                user == null ? UNKNOWN_USER_HASH : user.getPasswordHash());

        if (user == null || !passwordMatches) {
            errors.put(FORM, "error.login.wrong");
            if (user != null) {
                // A wrong password for a real account goes into the account activity log (FR-44).
                AccountEvents.record(user.getUserId(), "login.failed");
            }
        } else if (user.getAccountStatus() == AccountStatus.BLOCKED) {
            errors.put(FORM, "error.login.blocked");
        } else if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            errors.put(FORM, "error.login.inactive");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        if (user.isHibernated()) {
            // Signing in with the password ends the hibernation (Settings > Hibernate account).
            // The returned user still says "hibernated", so the page can welcome the member back.
            try (Connection con = DBConnection.getConnection()) {
                userDAO.reactivate(con, user.getUserId());
            }
        }
        return user;
    }

    /**
     * Returns the user of a "Remember me" cookie, or null if the cookie is not
     * valid or the account may no longer log in.
     */
    public User findRememberedUser(String cookieValue) throws SQLException {
        int userId = RememberMe.userId(cookieValue);
        if (userId == 0) {
            return null;
        }
        try (Connection con = DBConnection.getConnection()) {
            User user = userDAO.findById(con, userId);
            // A hibernated member signs in with the password again, which reactivates the account.
            boolean valid = RememberMe.isValid(cookieValue, user)
                    && user.getAccountStatus() == AccountStatus.ACTIVE && !user.isHibernated();
            return valid ? user : null;
        }
    }

    /** Returns the user, or null if the account is gone, deactivated, blocked or hibernated (FR-09). */
    public User findActiveUser(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            User user = userDAO.findById(con, userId);
            if (user == null || user.getAccountStatus() != AccountStatus.ACTIVE || user.isHibernated()) {
                return null;
            }
            user.setPasswordHash(null);
            return user;
        }
    }

    /**
     * Returns the user of an account signed into earlier in this browser
     * session, with its password hash, or null if the account may no longer
     * log in or its password changed since: then it needs the password again.
     */
    public User findSwitchable(SavedAccount saved) throws SQLException {
        if (saved == null) {
            return null;
        }
        try (Connection con = DBConnection.getConnection()) {
            User user = userDAO.findById(con, saved.getUserId());
            boolean valid = user != null && user.getAccountStatus() == AccountStatus.ACTIVE
                    && !user.isHibernated() && saved.matches(user.getPasswordHash());
            return valid ? user : null;
        }
    }

    /** Returns the user with the password hash, or null if the account may no longer log in. */
    public User findWithPassword(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            User user = userDAO.findById(con, userId);
            return user != null && user.getAccountStatus() == AccountStatus.ACTIVE && !user.isHibernated()
                    ? user : null;
        }
    }

    /** Checks every field and reports all problems at once (NFR-08). */
    private void validateRegistration(Registration form, String fullName, String email, String companyName)
            throws ValidationException {

        Map<String, String> errors = new LinkedHashMap<>();

        if (form.role() == null || !PUBLIC_ROLES.contains(form.role())) {
            errors.put("accountType", "error.accountType.required");
        }

        if (fullName.isEmpty()) {
            errors.put("fullName", "error.fullName.required");
        } else if (fullName.codePointCount(0, fullName.length()) > MAX_NAME_LENGTH) {
            errors.put("fullName", "error.fullName.tooLong");
        } else if (CONTROL_CHARS.matcher(fullName).find()) {
            errors.put("fullName", "error.fullName.characters");
        }

        if (form.role() == Role.EMPLOYER) {
            if (companyName.isEmpty()) {
                errors.put("companyName", "error.companyName.required");
            } else if (companyName.codePointCount(0, companyName.length()) > MAX_COMPANY_LENGTH) {
                errors.put("companyName", "error.companyName.tooLong");
            } else if (CONTROL_CHARS.matcher(companyName).find()) {
                errors.put("companyName", "error.companyName.characters");
            }
        }

        checkEmail(errors, email);
        checkNewPassword(errors, form.password(), form.confirmPassword());

        if (!form.termsAccepted()) {
            errors.put("terms", "register.terms.error");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    /** Checks an email address already cleaned by {@link #normalizeEmail}. */
    static void checkEmail(Map<String, String> errors, String email) {
        if (email.isEmpty()) {
            errors.put("email", "error.email.required");
        } else if (email.length() > MAX_EMAIL_LENGTH) {
            errors.put("email", "error.email.tooLong");
        } else if (!EMAIL_PATTERN.matcher(email).matches()) {
            errors.put("email", "error.email.invalid");
        }
    }

    /** The password rules, the same for registration and password reset. */
    static void checkNewPassword(Map<String, String> errors, String password, String confirmPassword) {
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
