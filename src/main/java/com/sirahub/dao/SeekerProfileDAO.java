package com.sirahub.dao;

import com.sirahub.model.SeekerProfile;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * Database access for the seeker_profiles table.
 */
public class SeekerProfileDAO {

    private static final String CREATE_EMPTY =
            "INSERT INTO seeker_profiles (user_id) VALUES (?)";

    private static final String FIND =
            "SELECT u.user_id, u.full_name, u.email, u.phone, p.education, p.skills, p.experience_years, p.resume_path,"
            + " p.headline, p.about, p.location, p.photo_path, p.cover_path, p.open_to_work, p.open_roles,"
            + " p.open_locations, p.open_workplaces, p.open_audience"
            + " FROM users u LEFT JOIN seeker_profiles p ON p.user_id = u.user_id WHERE u.user_id = ?";

    /** Only active Job Seekers have a professional profile that others can open. */
    private static final String FIND_MEMBER =
            FIND + " AND u.role = 'Job Seeker' AND u.account_status = 'Active' AND u.hibernated_at IS NULL";

    private static final String LOCK_PHOTO =
            "SELECT photo_path FROM seeker_profiles WHERE user_id = ? FOR UPDATE";

    private static final String UPDATE_INTRO =
            "UPDATE seeker_profiles SET headline = ?, about = ?, location = ? WHERE user_id = ?";

    private static final String UPDATE_PHOTO =
            "UPDATE seeker_profiles SET photo_path = ? WHERE user_id = ?";

    private static final String UPDATE_COVER =
            "UPDATE seeker_profiles SET cover_path = ? WHERE user_id = ?";

    private static final String FIND_COVER =
            "SELECT cover_path FROM seeker_profiles WHERE user_id = ?";

    private static final String UPDATE_OPEN =
            "UPDATE seeker_profiles SET open_to_work = ?, open_roles = ?, open_locations = ?, open_workplaces = ?,"
            + " open_audience = ? WHERE user_id = ?";

    private static final String UPDATE_SKILLS =
            "UPDATE seeker_profiles SET skills = ? WHERE user_id = ?";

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
        return find(con, FIND, userId);
    }

    /** Finds the profile of an active Job Seeker, or returns null for anyone else. */
    public SeekerProfile findMember(Connection con, int userId) throws SQLException {
        return find(con, FIND_MEMBER, userId);
    }

    private static SeekerProfile find(Connection con, String sql, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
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
                profile.setHeadline(rs.getString("headline"));
                profile.setAbout(rs.getString("about"));
                profile.setLocation(rs.getString("location"));
                profile.setPhotoFile(rs.getString("photo_path"));
                profile.setCoverFile(rs.getString("cover_path"));
                profile.setOpenToWork(rs.getBoolean("open_to_work"));
                profile.setOpenRoles(rs.getString("open_roles"));
                profile.setOpenLocations(rs.getString("open_locations"));
                String places = rs.getString("open_workplaces");
                profile.setOpenWorkplaces(places == null || places.isEmpty() ? List.of() : List.of(places.split(",")));
                if (rs.getString("open_audience") != null) {
                    profile.setOpenAudience(rs.getString("open_audience"));
                }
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

    /**
     * Returns the current photo file, or null, and keeps others from changing
     * the profile until the transaction ends. Every change of the professional
     * profile takes this lock first. A missing profile row is created here.
     */
    public String lockPhoto(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LOCK_PHOTO)) {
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

    /** Saves headline, about and location. */
    public void updateIntro(Connection con, SeekerProfile profile) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_INTRO)) {
            ps.setString(1, profile.getHeadline());
            ps.setString(2, profile.getAbout());
            ps.setString(3, profile.getLocation());
            ps.setInt(4, profile.getUserId());
            ps.executeUpdate();
        }
    }

    /** Sets the photo file. Null removes it. */
    public void updatePhoto(Connection con, int userId, String photoFile) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_PHOTO)) {
            ps.setString(1, photoFile);
            ps.setInt(2, userId);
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

    /** The cover file of the profile, or null. Call after lockPhoto, in the same transaction. */
    public String findCover(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_COVER)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /** Sets the cover file. Null removes it. */
    public void updateCover(Connection con, int userId, String coverFile) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_COVER)) {
            ps.setString(1, coverFile);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    /** Saves "Open to work" with its roles, places, workplaces and audience. */
    public void updateOpen(Connection con, SeekerProfile profile) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_OPEN)) {
            ps.setBoolean(1, profile.isOpenToWork());
            ps.setString(2, profile.getOpenRoles());
            ps.setString(3, profile.getOpenLocations());
            ps.setString(4, profile.getOpenWorkplaces().isEmpty() ? null : String.join(",", profile.getOpenWorkplaces()));
            ps.setString(5, profile.getOpenAudience());
            ps.setInt(6, profile.getUserId());
            ps.executeUpdate();
        }
    }

    /** Saves the skills, one comma-separated text, the same column as the profile form. */
    public void updateSkills(Connection con, int userId, String skills) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE_SKILLS)) {
            ps.setString(1, skills);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }
}
