package com.sirahub.dao;

import com.sirahub.model.ProfileEducation;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** The education entries of professional profiles. Every query names the owner. */
public class ProfileEducationDAO {

    private static final String COLUMNS =
            "SELECT education_id, user_id, institution, degree, field_of_study, start_year, end_year, description"
            + " FROM profile_education";

    /** Current studies first, then the latest. */
    private static final String FIND_BY_USER = COLUMNS + " WHERE user_id = ?"
            + " ORDER BY end_year IS NULL DESC, end_year DESC, start_year DESC, education_id DESC";

    private static final String FIND_OWN = COLUMNS + " WHERE user_id = ? AND education_id = ?";

    private static final String COUNT = "SELECT COUNT(*) FROM profile_education WHERE user_id = ?";

    private static final String INSERT =
            "INSERT INTO profile_education (institution, degree, field_of_study, start_year, end_year, description,"
            + " user_id) VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE =
            "UPDATE profile_education SET institution = ?, degree = ?, field_of_study = ?, start_year = ?,"
            + " end_year = ?, description = ? WHERE user_id = ? AND education_id = ?";

    private static final String DELETE = "DELETE FROM profile_education WHERE user_id = ? AND education_id = ?";

    public List<ProfileEducation> findByUser(Connection con, int userId) throws SQLException {
        List<ProfileEducation> entries = new ArrayList<>();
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
    public ProfileEducation findOwn(Connection con, int userId, int educationId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_OWN)) {
            ps.setInt(1, userId);
            ps.setInt(2, educationId);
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

    public void insert(Connection con, ProfileEducation entry) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            set(ps, entry);
            ps.setInt(7, entry.getUserId());
            ps.executeUpdate();
        }
    }

    /** Returns false if the user has no such entry. */
    public boolean update(Connection con, ProfileEducation entry) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE)) {
            set(ps, entry);
            ps.setInt(7, entry.getUserId());
            ps.setInt(8, entry.getEducationId());
            return ps.executeUpdate() == 1;
        }
    }

    /** Returns false if the user has no such entry. */
    public boolean delete(Connection con, int userId, int educationId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setInt(1, userId);
            ps.setInt(2, educationId);
            return ps.executeUpdate() == 1;
        }
    }

    private static void set(PreparedStatement ps, ProfileEducation entry) throws SQLException {
        ps.setString(1, entry.getInstitution());
        ps.setString(2, entry.getDegree());
        ps.setString(3, entry.getFieldOfStudy());
        setYear(ps, 4, entry.getStartYear());
        setYear(ps, 5, entry.getEndYear());
        ps.setString(6, entry.getDescription());
    }

    private static void setYear(PreparedStatement ps, int index, Integer year) throws SQLException {
        if (year == null) {
            ps.setNull(index, Types.SMALLINT);
        } else {
            ps.setInt(index, year);
        }
    }

    private static ProfileEducation map(ResultSet rs) throws SQLException {
        ProfileEducation entry = new ProfileEducation();
        entry.setEducationId(rs.getInt("education_id"));
        entry.setUserId(rs.getInt("user_id"));
        entry.setInstitution(rs.getString("institution"));
        entry.setDegree(rs.getString("degree"));
        entry.setFieldOfStudy(rs.getString("field_of_study"));
        entry.setStartYear(rs.getObject("start_year", Integer.class));
        entry.setEndYear(rs.getObject("end_year", Integer.class));
        entry.setDescription(rs.getString("description"));
        return entry;
    }
}
