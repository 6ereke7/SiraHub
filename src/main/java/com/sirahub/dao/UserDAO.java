package com.sirahub.dao;

import com.sirahub.model.AccountStatus;
import com.sirahub.model.Role;
import com.sirahub.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Database access for the users table. Every query uses a PreparedStatement
 * (NFR-02).
 *
 * Methods take a Connection from the caller, so the service layer can run
 * several DAO calls in one transaction.
 */
public class UserDAO {

    private static final String EXISTS_BY_EMAIL =
            "SELECT 1 FROM users WHERE email = ? LIMIT 1";

    private static final String INSERT =
            "INSERT INTO users (company_id, full_name, email, password_hash, phone, role, account_status)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SELECT =
            "SELECT user_id, company_id, full_name, email, password_hash, phone, role, account_status,"
            + " email_verified_at IS NOT NULL AS email_verified, hibernated_at IS NOT NULL AS hibernated FROM users";

    private static final String HIBERNATE =
            "UPDATE users SET hibernated_at = NOW() WHERE user_id = ? AND account_status = 'Active'"
            + " AND hibernated_at IS NULL";

    private static final String REACTIVATE =
            "UPDATE users SET hibernated_at = NULL WHERE user_id = ? AND hibernated_at IS NOT NULL";

    private static final String START_VERIFY =
            "UPDATE users SET verify_token_hash = ?, verify_expires = UTC_TIMESTAMP() + INTERVAL ? MINUTE"
            + " WHERE user_id = ? AND account_status = 'Active' AND email_verified_at IS NULL"
            + " AND (verify_expires IS NULL OR verify_expires <= UTC_TIMESTAMP() + INTERVAL ? MINUTE)";

    private static final String FINISH_VERIFY =
            "UPDATE users SET email_verified_at = NOW(), verify_token_hash = NULL, verify_expires = NULL"
            + " WHERE verify_token_hash = ? AND verify_expires > UTC_TIMESTAMP() AND account_status = 'Active'";

    private static final String COUNT_BY_ROLE =
            "SELECT role, COUNT(*) FROM users GROUP BY role";

    private static final String SET_COMPANY =
            "UPDATE users SET company_id = ? WHERE user_id = ? AND company_id IS NULL";

    private static final String UPDATE_CONTACT =
            "UPDATE users SET full_name = ?, phone = ? WHERE user_id = ?";

    private static final String START_RESET =
            "UPDATE users SET reset_token_hash = ?, reset_expires = UTC_TIMESTAMP() + INTERVAL ? MINUTE"
            + " WHERE user_id = ? AND account_status = 'Active'"
            + " AND (reset_expires IS NULL OR reset_expires <= UTC_TIMESTAMP() + INTERVAL ? MINUTE)";

    private static final String HAS_RESET =
            "SELECT 1 FROM users WHERE reset_token_hash = ? AND reset_expires > UTC_TIMESTAMP()"
            + " AND account_status = 'Active'";

    private static final String FINISH_RESET =
            "UPDATE users SET password_hash = ?, reset_token_hash = NULL, reset_expires = NULL"
            + " WHERE reset_token_hash = ? AND reset_expires > UTC_TIMESTAMP() AND account_status = 'Active'";

    private static final String CANCEL_RESET =
            "UPDATE users SET reset_token_hash = NULL, reset_expires = NULL WHERE user_id = ?";

    private static final String FIND_HR_MANAGERS =
            "SELECT user_id, full_name, email, account_status, password_hash LIKE 'invited:%' AS invited,"
            + " reset_expires IS NOT NULL AND reset_expires > UTC_TIMESTAMP() AS invite_open FROM users"
            + " WHERE company_id = ? AND role = 'HR Manager' ORDER BY full_name, user_id";

    /** The start of the password_hash of an invited HR Manager: no password matches it (PasswordUtil). */
    public static final String INVITED_PREFIX = "invited:";

    private static final String INVITED_HR = " AND account_status = 'Active' AND role = 'HR Manager'"
            + " AND password_hash LIKE 'invited:%'";

    private static final String START_INVITE =
            "UPDATE users SET reset_token_hash = ?, reset_expires = UTC_TIMESTAMP() + INTERVAL ? MINUTE"
            + " WHERE user_id = ? AND company_id = ?" + INVITED_HR;

    private static final String FIND_INVITE =
            "SELECT u.full_name, u.email, c.company_name FROM users u JOIN companies c ON c.company_id = u.company_id"
            + " WHERE u.reset_token_hash = ? AND u.reset_expires > UTC_TIMESTAMP()"
            + " AND u.account_status = 'Active' AND u.role = 'HR Manager' AND u.password_hash LIKE 'invited:%'";

    private static final String FINISH_INVITE =
            "UPDATE users SET password_hash = ?, reset_token_hash = NULL, reset_expires = NULL,"
            + " email_verified_at = COALESCE(email_verified_at, NOW())"
            + " WHERE reset_token_hash = ? AND reset_expires > UTC_TIMESTAMP()" + INVITED_HR;

    private static final String CHANGE_HR_MANAGER_STATUS =
            "UPDATE users SET account_status = ?"
            + " WHERE user_id = ? AND company_id = ? AND role = 'HR Manager' AND account_status = ?";

    private static final String CHANGE_PASSWORD =
            "UPDATE users SET password_hash = ?, reset_token_hash = NULL, reset_expires = NULL WHERE user_id = ?";

    /** Finds the account with this email address, or returns null. */
    public User findByEmail(Connection con, String email) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE email = ?")) {
            ps.setString(1, email);
            return findOne(ps);
        }
    }

    /** Finds the account with this id, or returns null. */
    public User findById(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT + " WHERE user_id = ?")) {
            ps.setInt(1, userId);
            return findOne(ps);
        }
    }

    /** Counts the accounts of each role. A role without accounts gets 0. */
    public Map<Role, Integer> countByRole(Connection con) throws SQLException {
        Map<Role, Integer> counts = new EnumMap<>(Role.class);
        for (Role role : Role.values()) {
            counts.put(role, 0);
        }
        try (PreparedStatement ps = con.prepareStatement(COUNT_BY_ROLE);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(Role.fromDbValue(rs.getString(1)), rs.getInt(2));
            }
        }
        return counts;
    }

    private static User findOne(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            User user = new User();
            user.setUserId(rs.getInt("user_id"));
            user.setCompanyId(rs.getObject("company_id", Integer.class));
            user.setFullName(rs.getString("full_name"));
            user.setEmail(rs.getString("email"));
            user.setPasswordHash(rs.getString("password_hash"));
            user.setPhone(rs.getString("phone"));
            user.setRole(Role.fromDbValue(rs.getString("role")));
            user.setAccountStatus(AccountStatus.fromDbValue(rs.getString("account_status")));
            user.setEmailVerified(rs.getBoolean("email_verified"));
            user.setHibernated(rs.getBoolean("hibernated"));
            return user;
        }
    }

    /** Returns true if an account already uses this email address. */
    public boolean existsByEmail(Connection con, String email) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(EXISTS_BY_EMAIL)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Links an Employer to their new company. Returns false if they already have one. */
    public boolean setCompany(Connection con, int userId, int companyId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SET_COMPANY)) {
            ps.setInt(1, companyId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Changes the name and phone number of an account (FR-07). */
    public void updateContact(Connection con, int userId, String fullName, String phone) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_CONTACT)) {
            ps.setString(1, fullName);
            ps.setString(2, phone);
            ps.setInt(3, userId);
            ps.executeUpdate();
        }
    }

    /** Finds the HR Managers of a company by name, without their password hashes (FR-22). */
    public List<User> findHrManagers(Connection con, int companyId) throws SQLException {
        List<User> managers = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(FIND_HR_MANAGERS)) {
            ps.setInt(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User user = new User();
                    user.setUserId(rs.getInt("user_id"));
                    user.setFullName(rs.getString("full_name"));
                    user.setEmail(rs.getString("email"));
                    user.setRole(Role.HR_MANAGER);
                    user.setAccountStatus(AccountStatus.fromDbValue(rs.getString("account_status")));
                    user.setInvited(rs.getBoolean("invited"));
                    user.setInviteOpen(rs.getBoolean("invite_open"));
                    managers.add(user);
                }
            }
        }
        return managers;
    }

    /**
     * Stores the hash of a new invitation token for an invited HR Manager of
     * this company. An older link stops working.
     *
     * @return false if this is not an invited, active HR Manager of the company
     */
    public boolean startInvite(Connection con, int companyId, int userId, String tokenHash, int validMinutes)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(START_INVITE)) {
            ps.setString(1, tokenHash);
            ps.setInt(2, validMinutes);
            ps.setInt(3, userId);
            ps.setInt(4, companyId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Returns name, email and company name of the invitation with this token, or null if it does not work. */
    public String[] findInvite(Connection con, String tokenHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_INVITE)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new String[] {rs.getString(1), rs.getString(2), rs.getString(3)} : null;
            }
        }
    }

    /**
     * Stores the first password and removes the token in one statement, so an
     * invitation works once. The email address counts as confirmed: the link was sent there.
     */
    public boolean finishInvite(Connection con, String tokenHash, String passwordHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FINISH_INVITE)) {
            ps.setString(1, passwordHash);
            ps.setString(2, tokenHash);
            return ps.executeUpdate() == 1;
        }
    }

    /** Changes the status of an HR Manager of this company. Returns false if it was not "from". */
    public boolean changeHrManagerStatus(Connection con, int companyId, int userId, AccountStatus from,
            AccountStatus to) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CHANGE_HR_MANAGER_STATUS)) {
            ps.setString(1, to.getDbValue());
            ps.setInt(2, userId);
            ps.setInt(3, companyId);
            ps.setString(4, from.getDbValue());
            return ps.executeUpdate() == 1;
        }
    }

    /** Stores a new password. A reset link sent earlier stops working. */
    public void changePassword(Connection con, int userId, String passwordHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CHANGE_PASSWORD)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    /**
     * Stores the hash of a new reset token. An older link stops working.
     *
     * @param validMinutes how long the link works
     * @param pauseMinutes an account that got a link less than this time ago gets no new one
     * @return false if nothing was stored
     */
    public boolean startReset(Connection con, int userId, String tokenHash, int validMinutes, int pauseMinutes)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(START_RESET)) {
            ps.setString(1, tokenHash);
            ps.setInt(2, validMinutes);
            ps.setInt(3, userId);
            ps.setInt(4, validMinutes - pauseMinutes);
            return ps.executeUpdate() == 1;
        }
    }

    /** True if an active account has this reset token and it has not expired. */
    public boolean hasReset(Connection con, String tokenHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(HAS_RESET)) {
            ps.setString(1, tokenHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Stores the new password and removes the token in one statement, so a
     * link can never be used twice. Returns false if the token is not valid.
     */
    public boolean finishReset(Connection con, String tokenHash, String passwordHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FINISH_RESET)) {
            ps.setString(1, passwordHash);
            ps.setString(2, tokenHash);
            return ps.executeUpdate() == 1;
        }
    }

    /** Hides an active account from others until the next sign-in. Returns false if it was not active. */
    public boolean hibernate(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(HIBERNATE)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Shows a hibernated account again. Returns true if it was hibernated. */
    public boolean reactivate(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(REACTIVATE)) {
            ps.setInt(1, userId);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Stores the hash of a new email verification token, like startReset.
     *
     * @return false if nothing was stored: already verified, or a link was sent less than pauseMinutes ago
     */
    public boolean startVerify(Connection con, int userId, String tokenHash, int validMinutes, int pauseMinutes)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(START_VERIFY)) {
            ps.setString(1, tokenHash);
            ps.setInt(2, validMinutes);
            ps.setInt(3, userId);
            ps.setInt(4, validMinutes - pauseMinutes);
            return ps.executeUpdate() == 1;
        }
    }

    /** Marks the email address verified and uses up the link. Returns false if the link is not valid. */
    public boolean finishVerify(Connection con, String tokenHash) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FINISH_VERIFY)) {
            ps.setString(1, tokenHash);
            return ps.executeUpdate() == 1;
        }
    }

    /** Removes the email verification token of an account. */
    public void cancelVerify(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE users SET verify_token_hash = NULL, verify_expires = NULL WHERE user_id = ?")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    /** Removes the reset token of an account. */
    public void cancelReset(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CANCEL_RESET)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    /**
     * Inserts a new user and returns the generated user_id. The id is also
     * set on the given User.
     */
    public int insert(Connection con, User user) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            if (user.getCompanyId() == null) {
                ps.setNull(1, java.sql.Types.INTEGER);
            } else {
                ps.setInt(1, user.getCompanyId());
            }
            ps.setString(2, user.getFullName());
            ps.setString(3, user.getEmail());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getPhone());
            ps.setString(6, user.getRole().getDbValue());
            ps.setString(7, user.getAccountStatus().getDbValue());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Inserting the user returned no generated id.");
                }
                int id = keys.getInt(1);
                user.setUserId(id);
                return id;
            }
        }
    }
}
