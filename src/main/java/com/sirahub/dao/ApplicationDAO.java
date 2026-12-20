package com.sirahub.dao;

import com.sirahub.model.Application;
import com.sirahub.model.ApplicationFilter;
import com.sirahub.model.ApplicationStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Database access for the applications table. The queries for a Job Seeker
 * always contain the seeker's id, and the queries for an Employer the id of
 * the company, so nobody reaches the applications of others (NFR-05).
 */
public class ApplicationDAO {

    private static final String SELECT =
            "SELECT a.application_id, a.job_id, j.job_title, co.company_name, j.posted_by, a.seeker_id, u.full_name,"
            + " a.resume_path, a.cover_letter, a.status, DATE(a.applied_at) AS applied_on,"
            + " DATE(a.updated_at) AS updated_on"
            + " FROM applications a"
            + " JOIN jobs j ON j.job_id = a.job_id"
            + " JOIN companies co ON co.company_id = j.company_id"
            + " JOIN users u ON u.user_id = a.seeker_id";

    private static final String NEWEST_FIRST =
            " ORDER BY a.applied_at DESC, a.application_id DESC LIMIT ? OFFSET ?";

    private static final String INSERT =
            "INSERT INTO applications (job_id, seeker_id, resume_path, cover_letter, status)"
            + " VALUES (?, ?, ?, ?, 'Submitted')";

    private static final String WITHDRAW =
            "UPDATE applications SET status = 'Withdrawn'"
            + " WHERE application_id = ? AND seeker_id = ? AND status IN ('Submitted', 'Shortlisted')";

    private static final String COUNT_BY_JOB =
            "SELECT a.job_id, COUNT(*) FROM applications a JOIN jobs j ON j.job_id = a.job_id"
            + " WHERE j.company_id = ? GROUP BY a.job_id";

    /** Saves a new application and returns its application_id. */
    public int insert(Connection con, int jobId, int seekerId, String cvFile, String coverLetter)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, jobId);
            ps.setInt(2, seekerId);
            ps.setString(3, cvFile);
            ps.setString(4, coverLetter);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Inserting the application returned no generated id.");
                }
                return keys.getInt(1);
            }
        }
    }

    /** Returns the id of the seeker's application for this vacancy in any status, or 0 (FR-15). */
    public int findId(Connection con, int jobId, int seekerId) throws SQLException {
        return number(con, "SELECT application_id FROM applications WHERE job_id = ? AND seeker_id = ?",
                jobId, seekerId);
    }

    /** Finds an application of this Job Seeker, or returns null. */
    public Application findOwn(Connection con, int seekerId, int applicationId) throws SQLException {
        return first(find(con, " WHERE a.seeker_id = ? AND a.application_id = ?", seekerId, applicationId));
    }

    /** Finds an application for a vacancy of this company, or returns null. */
    public Application findForCompany(Connection con, int companyId, int applicationId) throws SQLException {
        return first(find(con, " WHERE j.company_id = ? AND a.application_id = ?", companyId, applicationId));
    }

    /** Finds the applications of a Job Seeker, newest first. */
    public List<Application> findBySeeker(Connection con, int seekerId, int limit, int offset) throws SQLException {
        return find(con, " WHERE a.seeker_id = ?" + NEWEST_FIRST, seekerId, limit, offset);
    }

    /** Finds the applications for a vacancy of this company, newest first. */
    public List<Application> findByJob(Connection con, int companyId, int jobId, int limit, int offset)
            throws SQLException {
        return find(con, " WHERE j.company_id = ? AND a.job_id = ?" + NEWEST_FIRST, companyId, jobId, limit, offset);
    }

    public int countBySeeker(Connection con, int seekerId) throws SQLException {
        return number(con, "SELECT COUNT(*) FROM applications WHERE seeker_id = ?", seekerId);
    }

    /** Counts the applications for each vacancy of a company. Vacancies without any are not in the map. */
    public Map<Integer, Integer> countByJob(Connection con, int companyId) throws SQLException {
        Map<Integer, Integer> counts = new HashMap<>();
        try (PreparedStatement ps = prepare(con, COUNT_BY_JOB, companyId);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getInt(1), rs.getInt(2));
            }
        }
        return counts;
    }

    /** True if an application uses this CV file, so it must not be deleted. */
    public boolean usesCv(Connection con, int seekerId, String cvFile) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM applications WHERE seeker_id = ? AND resume_path = ? LIMIT 1")) {
            ps.setInt(1, seekerId);
            ps.setString(2, cvFile);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Withdraws an application (FR-18). Returns false if it is not the seeker's or its status does not allow it. */
    public boolean withdraw(Connection con, int seekerId, int applicationId) throws SQLException {
        try (PreparedStatement ps = prepare(con, WITHDRAW, applicationId, seekerId)) {
            return ps.executeUpdate() == 1;
        }
    }

    /** Finds the applications of a company that match the filter, newest first (FR-29). */
    public List<Application> findByCompany(Connection con, int companyId, ApplicationFilter filter, int limit,
            int offset) throws SQLException {
        List<Object> values = new ArrayList<>();
        String sql = SELECT + companyFilter(companyId, filter, values) + NEWEST_FIRST;
        values.add(limit);
        values.add(offset);
        List<Application> applications = new ArrayList<>();
        try (PreparedStatement ps = prepareFiltered(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                applications.add(map(rs));
            }
        }
        return applications;
    }

    public int countByCompany(Connection con, int companyId, ApplicationFilter filter) throws SQLException {
        List<Object> values = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM applications a JOIN jobs j ON j.job_id = a.job_id"
                + " JOIN users u ON u.user_id = a.seeker_id" + companyFilter(companyId, filter, values);
        try (PreparedStatement ps = prepareFiltered(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Counts the applications of a company in each status. A status without any gets 0. */
    public Map<ApplicationStatus, Integer> countByStatus(Connection con, int companyId) throws SQLException {
        Map<ApplicationStatus, Integer> counts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            counts.put(status, 0);
        }
        try (PreparedStatement ps = prepare(con, "SELECT a.status, COUNT(*) FROM applications a"
                + " JOIN jobs j ON j.job_id = a.job_id WHERE j.company_id = ? GROUP BY a.status", companyId);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(ApplicationStatus.fromDbValue(rs.getString(1)), rs.getInt(2));
            }
        }
        return counts;
    }

    /** Finds the vacancies of a company that have applications: job_id and title, by title. */
    public Map<Integer, String> findVacancyTitles(Connection con, int companyId) throws SQLException {
        Map<Integer, String> titles = new LinkedHashMap<>();
        try (PreparedStatement ps = prepare(con, "SELECT j.job_id, j.job_title FROM jobs j WHERE j.company_id = ?"
                + " AND EXISTS (SELECT 1 FROM applications a WHERE a.job_id = j.job_id)"
                + " ORDER BY j.job_title, j.job_id", companyId);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                titles.put(rs.getInt(1), rs.getString(2));
            }
        }
        return titles;
    }

    /** Keeps others from changing this application until the transaction ends. */
    public void lock(Connection con, int applicationId) throws SQLException {
        number(con, "SELECT application_id FROM applications WHERE application_id = ? FOR UPDATE", applicationId);
    }

    /** Sets the status. The caller has locked the application and checked that the change is allowed. */
    public void updateStatus(Connection con, int applicationId, ApplicationStatus status) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE applications SET status = ? WHERE application_id = ?")) {
            ps.setString(1, status.getDbValue());
            ps.setInt(2, applicationId);
            ps.executeUpdate();
        }
    }

    /** Adds the value of every "?" to the list. */
    private static String companyFilter(int companyId, ApplicationFilter filter, List<Object> values) {
        StringBuilder sql = new StringBuilder(" WHERE j.company_id = ?");
        values.add(companyId);
        if (filter.getStatus() != null) {
            sql.append(" AND a.status = ?");
            values.add(filter.getStatus().getDbValue());
        }
        if (filter.getJobId() != 0) {
            sql.append(" AND a.job_id = ?");
            values.add(filter.getJobId());
        }
        if (!filter.getName().isEmpty()) {
            // % and _ typed by the user are plain characters.
            sql.append(" AND u.full_name LIKE ? ESCAPE '!'");
            values.add("%" + filter.getName().replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%");
        }
        return sql.toString();
    }

    private static PreparedStatement prepareFiltered(Connection con, String sql, List<Object> values)
            throws SQLException {
        PreparedStatement ps = con.prepareStatement(sql);
        for (int i = 0; i < values.size(); i++) {
            ps.setObject(i + 1, values.get(i));
        }
        return ps;
    }

    private static List<Application> find(Connection con, String condition, int... values) throws SQLException {
        List<Application> applications = new ArrayList<>();
        try (PreparedStatement ps = prepare(con, SELECT + condition, values);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                applications.add(map(rs));
            }
        }
        return applications;
    }

    private static Application first(List<Application> applications) {
        return applications.isEmpty() ? null : applications.get(0);
    }

    /** Reads one number. No row gives 0. */
    private static int number(Connection con, String sql, int... values) throws SQLException {
        try (PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static PreparedStatement prepare(Connection con, String sql, int... values) throws SQLException {
        PreparedStatement ps = con.prepareStatement(sql);
        for (int i = 0; i < values.length; i++) {
            ps.setInt(i + 1, values[i]);
        }
        return ps;
    }

    private static Application map(ResultSet rs) throws SQLException {
        Application application = new Application();
        application.setApplicationId(rs.getInt("application_id"));
        application.setJobId(rs.getInt("job_id"));
        application.setJobTitle(rs.getString("job_title"));
        application.setCompanyName(rs.getString("company_name"));
        application.setEmployerId(rs.getInt("posted_by"));
        application.setSeekerId(rs.getInt("seeker_id"));
        application.setSeekerName(rs.getString("full_name"));
        application.setCvFile(rs.getString("resume_path"));
        application.setCoverLetter(rs.getString("cover_letter"));
        application.setStatus(ApplicationStatus.fromDbValue(rs.getString("status")));
        application.setAppliedOn(rs.getObject("applied_on", LocalDate.class));
        application.setUpdatedOn(rs.getObject("updated_on", LocalDate.class));
        return application;
    }
}
