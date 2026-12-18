package com.sirahub.dao;

import com.sirahub.model.Job;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Database access for the jobs table. Every query uses a PreparedStatement
 * (NFR-02).
 */
public class JobDAO {

    /** A vacancy is visible when it is Open and its deadline has not passed (FR-26). */
    static final String IS_OPEN = "j.status = 'Open' AND j.deadline >= CURRENT_DATE";

    private static final String FROM_OPEN_JOBS =
            " FROM jobs j"
            + " JOIN companies co ON co.company_id = j.company_id"
            + " LEFT JOIN job_categories c ON c.category_id = j.category_id"
            + " WHERE " + IS_OPEN;

    private static final String SELECT_COLUMNS =
            "SELECT j.job_id, j.job_title, co.company_name, c.category_name, j.location, j.employment_type,"
            + " j.salary_min, j.salary_max, j.deadline, j.job_description, j.requirements, j.responsibilities";

    /**
     * Finds open vacancies, newest first. Filters that are empty or null are
     * not applied.
     *
     * @param keyword part of the job title or company name (FR-10)
     * @param location part of the location (FR-11)
     * @param categoryId category to show (FR-11)
     * @param employmentType for example "Internship" (FR-11)
     */
    public List<Job> findOpen(Connection con, String keyword, String location, Integer categoryId,
            String employmentType, int limit, int offset) throws SQLException {
        List<Object> values = new ArrayList<>();
        String sql = SELECT_COLUMNS + FROM_OPEN_JOBS
                + filters(keyword, location, categoryId, employmentType, values)
                + " ORDER BY j.created_at DESC, j.job_id DESC LIMIT ? OFFSET ?";
        values.add(limit);
        values.add(offset);

        List<Job> jobs = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    jobs.add(map(rs));
                }
            }
        }
        return jobs;
    }

    /** Counts the open vacancies that match the same filters. */
    public int countOpen(Connection con, String keyword, String location, Integer categoryId,
            String employmentType) throws SQLException {
        List<Object> values = new ArrayList<>();
        String sql = "SELECT COUNT(*)" + FROM_OPEN_JOBS
                + filters(keyword, location, categoryId, employmentType, values);
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, values);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Counts the companies that have at least one open vacancy. */
    public int countHiringCompanies(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(DISTINCT j.company_id)" + FROM_OPEN_JOBS);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Builds the extra conditions. Only placeholders go into the SQL, never user text. */
    private static String filters(String keyword, String location, Integer categoryId,
            String employmentType, List<Object> values) {
        StringBuilder sql = new StringBuilder();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (j.job_title LIKE ? ESCAPE '!' OR co.company_name LIKE ? ESCAPE '!')");
            values.add(contains(keyword));
            values.add(contains(keyword));
        }
        if (location != null && !location.isEmpty()) {
            sql.append(" AND j.location LIKE ? ESCAPE '!'");
            values.add(contains(location));
        }
        if (categoryId != null) {
            sql.append(" AND j.category_id = ?");
            values.add(categoryId);
        }
        if (employmentType != null && !employmentType.isEmpty()) {
            sql.append(" AND j.employment_type = ?");
            values.add(employmentType);
        }
        return sql.toString();
    }

    /** LIKE pattern for "contains", where % and _ typed by the user are plain characters. */
    private static String contains(String text) {
        return "%" + text.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    private static void bind(PreparedStatement ps, List<Object> values) throws SQLException {
        for (int i = 0; i < values.size(); i++) {
            ps.setObject(i + 1, values.get(i));
        }
    }

    private static Job map(ResultSet rs) throws SQLException {
        Job job = new Job();
        job.setJobId(rs.getInt("job_id"));
        job.setTitle(rs.getString("job_title"));
        job.setCompanyName(rs.getString("company_name"));
        job.setCategoryName(rs.getString("category_name"));
        job.setLocation(rs.getString("location"));
        job.setEmploymentType(rs.getString("employment_type"));
        job.setSalaryMin(rs.getBigDecimal("salary_min"));
        job.setSalaryMax(rs.getBigDecimal("salary_max"));
        job.setDeadline(rs.getObject("deadline", LocalDate.class));
        job.setDescription(rs.getString("job_description"));
        job.setRequirements(rs.getString("requirements"));
        job.setResponsibilities(rs.getString("responsibilities"));
        return job;
    }
}
