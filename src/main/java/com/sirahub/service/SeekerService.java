package com.sirahub.service;

import com.sirahub.dao.ApplicationDAO;
import com.sirahub.dao.SeekerProfileDAO;
import com.sirahub.dao.UserDAO;
import com.sirahub.model.SeekerProfile;
import com.sirahub.util.DBConnection;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The profile (FR-07) and the CV (FR-13) of one Job Seeker. The user id always
 * comes from the seeker's own session.
 */
public class SeekerService {

    private static final int MAX_SKILLS_LENGTH = 2000;
    private static final int MAX_EXPERIENCE_YEARS = 60;

    private final SeekerProfileDAO profileDAO = new SeekerProfileDAO();
    private final UserDAO userDAO = new UserDAO();
    private final ApplicationDAO applicationDAO = new ApplicationDAO();

    public SeekerProfile find(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return profileDAO.find(con, userId);
        }
    }

    /** The saved values as form fields. */
    public Map<String, String> toForm(SeekerProfile profile) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("fullName", profile.getFullName());
        form.put("phone", profile.getPhone());
        form.put("education", profile.getEducation());
        form.put("experienceYears", String.valueOf(profile.getExperienceYears()));
        form.put("skills", profile.getSkills());
        return form;
    }

    /** Saves the profile. The name and phone number belong to the account, so two tables change together. */
    public void save(int userId, Map<String, String> input) throws ValidationException, SQLException {
        SeekerProfile profile = read(input);
        profile.setUserId(userId);
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                profileDAO.lockCv(con, userId);
                userDAO.updateContact(con, userId, profile.getFullName(), profile.getPhone());
                profileDAO.update(con, profile);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Stores a new CV, which replaces the current one. */
    public void saveCv(int userId, String originalName, InputStream data)
            throws ValidationException, IOException, SQLException {
        String stored = CvStorage.store(originalName, data);
        try {
            changeCv(userId, stored);
        } catch (SQLException | RuntimeException e) {
            CvStorage.delete(stored);
            throw e;
        }
    }

    /** Removes the CV from the profile. Applications that were sent with it keep their copy. */
    public void deleteCv(int userId) throws SQLException {
        changeCv(userId, null);
    }

    private void changeCv(int userId, String newFile) throws SQLException {
        String oldFile;
        boolean stillUsed;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                // Applying takes the same lock, so no application can start to use the old file now.
                oldFile = profileDAO.lockCv(con, userId);
                stillUsed = oldFile != null && applicationDAO.usesCv(con, userId, oldFile);
                profileDAO.updateCv(con, userId, newFile);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
        if (!stillUsed) {
            CvStorage.delete(oldFile);
        }
    }

    private static SeekerProfile read(Map<String, String> input) throws ValidationException {
        FormInput form = new FormInput(input);
        SeekerProfile profile = new SeekerProfile();
        profile.setFullName(form.line("fullName", AuthService.MAX_NAME_LENGTH, true));
        profile.setPhone(form.line("phone", 20, false));
        profile.setEducation(form.line("education", 100, false));
        profile.setSkills(form.text("skills", MAX_SKILLS_LENGTH, false));
        if (profile.getPhone() != null && !CompanyService.PHONE.matcher(profile.getPhone()).matches()) {
            form.error("phone", "error.phone");
        }

        String years = form.line("experienceYears", 10, false);
        if (years != null && (!years.matches("[0-9]{1,3}") || Integer.parseInt(years) > MAX_EXPERIENCE_YEARS)) {
            form.error("experienceYears", "error.experienceYears");
        } else if (years != null) {
            profile.setExperienceYears(Integer.parseInt(years));
        }
        form.throwIfInvalid();
        return profile;
    }
}
