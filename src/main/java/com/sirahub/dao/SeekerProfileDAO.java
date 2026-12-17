package com.sirahub.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Database access for the seeker_profiles table.
 */
public class SeekerProfileDAO {

    private static final String CREATE_EMPTY =
            "INSERT INTO seeker_profiles (user_id) VALUES (?)";

    /**
     * Creates the empty profile row for a new Job Seeker. dbschema.md says
     * this happens in the same transaction as the account. The other columns
     * keep their schema defaults until the seeker edits the profile.
     */
    public void createEmpty(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CREATE_EMPTY)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }
}
