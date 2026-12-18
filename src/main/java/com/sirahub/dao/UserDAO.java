package com.sirahub.dao;

import com.sirahub.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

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
