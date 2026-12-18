package com.sirahub.dao;

import com.sirahub.model.AccountStatus;
import com.sirahub.model.Role;
import com.sirahub.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.EnumMap;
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
            "SELECT user_id, company_id, full_name, email, password_hash, phone, role, account_status FROM users";

    private static final String COUNT_BY_ROLE =
            "SELECT role, COUNT(*) FROM users GROUP BY role";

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
