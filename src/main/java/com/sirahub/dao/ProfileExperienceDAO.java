package com.sirahub.dao;

import com.sirahub.model.ProfileExperience;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The work experience of professional profiles. Every query names the owner. */
public class ProfileExperienceDAO {

    private static final String COLUMNS =
            "SELECT experience_id, user_id, job_title, organization, employment_type, location, start_date, end_date, description"
            + " FROM profile_experience";

    /** Current positions first, then the latest. */
    private static final String FIND_BY_USER = COLUMNS + " WHERE user_id = ?"
            + " ORDER BY end_date IS NULL DESC, end_date DESC, start_date DESC, experience_id DESC";

    private static final String FIND_OWN = COLUMNS + " WHERE user_id = ? AND experience_id = ?";

    private static final String COUNT = "SELECT COUNT(*) FROM profile_experience WHERE user_id = ?";

    private static final String INSERT =
            "INSERT INTO profile_experience (job_title, organization, location, start_date, end_date, description,"
            + " employment_type, user_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE =
            "UPDATE profile_experience SET job_title = ?, organization = ?, location = ?, start_date = ?,"
            + " end_date = ?, description = ?, employment_type = ? WHERE user_id = ? AND experience_id = ?";

    private static final String DELETE = "DELETE FROM profile_experience WHERE user_id = ? AND experience_id = ?";

    public List<ProfileExperience> findByUser(Connection con, int userId) throws SQLException {
        List<ProfileExperience> entries = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(FIND_BY_USER)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    entries.add(map(rs));
                }
            }
        }
        return entries;
    }

    /** Finds an entry of this user, or returns null. */
    public ProfileExperience findOwn(Connection con, int userId, int experienceId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_OWN)) {
            ps.setInt(1, userId);
            ps.setInt(2, experienceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public int count(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void insert(Connection con, ProfileExperience entry) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            set(ps, entry);
            ps.setInt(8, entry.getUserId());
            ps.executeUpdate();
        }
    }

    /** Returns false if the user has no such entry. */
    public boolean update(Connection con, ProfileExperience entry) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE)) {
            set(ps, entry);
            ps.setInt(8, entry.getUserId());
            ps.setInt(9, entry.getExperienceId());
            return ps.executeUpdate() == 1;
        }
    }

    /** Returns false if the user has no such entry. */
    public boolean delete(Connection con, int userId, int experienceId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setInt(1, userId);
            ps.setInt(2, experienceId);
            return ps.executeUpdate() == 1;
        }
    }

    private static void set(PreparedStatement ps, ProfileExperience entry) throws SQLException {
        ps.setString(1, entry.getJobTitle());
        ps.setString(2, entry.getOrganization());
        ps.setString(3, entry.getLocation());
        ps.setObject(4, entry.getStartDate());
        ps.setObject(5, entry.getEndDate());
        ps.setString(6, entry.getDescription());
        ps.setString(7, entry.getEmploymentType());
    }

    private static ProfileExperience map(ResultSet rs) throws SQLException {
        ProfileExperience entry = new ProfileExperience();
        entry.setExperienceId(rs.getInt("experience_id"));
        entry.setUserId(rs.getInt("user_id"));
        entry.setJobTitle(rs.getString("job_title"));
        entry.setOrganization(rs.getString("organization"));
        entry.setEmploymentType(rs.getString("employment_type"));
        entry.setLocation(rs.getString("location"));
        entry.setStartDate(rs.getObject("start_date", LocalDate.class));
        entry.setEndDate(rs.getObject("end_date", LocalDate.class));
        entry.setDescription(rs.getString("description"));
        return entry;
    }
}
