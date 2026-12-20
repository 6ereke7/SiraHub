package com.sirahub.dao;

import com.sirahub.model.SeekerProfile;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Database access for the seeker_profiles table.
 */
public class SeekerProfileDAO {

    private static final String CREATE_EMPTY =
            "INSERT INTO seeker_profiles (user_id) VALUES (?)";

    private static final String FIND =
            "SELECT u.user_id, u.full_name, u.email, u.phone, p.education, p.skills, p.experience_years, p.resume_path"
            + " FROM users u LEFT JOIN seeker_profiles p ON p.user_id = u.user_id WHERE u.user_id = ?";

    private static final String LOCK_CV =
            "SELECT resume_path FROM seeker_profiles WHERE user_id = ? FOR UPDATE";

    private static final String UPDATE =
            "UPDATE seeker_profiles SET education = ?, skills = ?, experience_years = ? WHERE user_id = ?";

    private static final String UPDATE_CV =
            "UPDATE seeker_profiles SET resume_path = ? WHERE user_id = ?";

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

    /** Finds the profile with the contact details of the account, or returns null. */
    public SeekerProfile find(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                SeekerProfile profile = new SeekerProfile();
                profile.setUserId(rs.getInt("user_id"));
                profile.setFullName(rs.getString("full_name"));
                profile.setEmail(rs.getString("email"));
                profile.setPhone(rs.getString("phone"));
                profile.setEducation(rs.getString("education"));
                profile.setSkills(rs.getString("skills"));
                profile.setExperienceYears(rs.getInt("experience_years"));
                profile.setCvFile(rs.getString("resume_path"));
                return profile;
            }
        }
    }

    /**
     * Returns the current CV file, or null, and keeps others from changing the
     * profile until the transaction ends. An account that became a Job Seeker
     * later has no profile row yet, so it gets one here.
     */
    public String lockCv(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LOCK_CV)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString(1);
                }
            }
        }
        createEmpty(con, userId);
        return null;
    }

    public void update(Connection con, SeekerProfile profile) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE)) {
            ps.setString(1, profile.getEducation());
            ps.setString(2, profile.getSkills());
            ps.setInt(3, profile.getExperienceYears());
            ps.setInt(4, profile.getUserId());
            ps.executeUpdate();
        }
    }

    /** Sets the current CV file. Null removes it. */
    public void updateCv(Connection con, int userId, String cvFile) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_CV)) {
            ps.setString(1, cvFile);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }
}
