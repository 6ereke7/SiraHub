package com.sirahub.dao;

import com.sirahub.model.Job;
import com.sirahub.model.JobStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Database access for the jobs table. Every query uses a PreparedStatement
 * (NFR-02).
 */
public class JobDAO {

    /** A vacancy is visible when it is Open and its deadline has not passed (FR-26). */
    /** Public vacancies: approved, before the deadline, of a company that is not suspended (FR-41). */
    static final String IS_OPEN = "j.status = 'Open' AND j.deadline >= CURRENT_DATE"
            + " AND EXISTS (SELECT 1 FROM companies oc WHERE oc.company_id = j.company_id AND oc.status = 'Active')";

    private static final String FROM_OPEN_JOBS =
            " FROM jobs j"
            + " JOIN companies co ON co.company_id = j.company_id"
            + " LEFT JOIN job_categories c ON c.category_id = j.category_id"
            + " WHERE " + IS_OPEN;

    private static final String SELECT_COLUMNS =
            "SELECT j.job_id, j.job_title, co.company_name, c.category_name, j.location, j.employment_type,"
            + " j.salary_min, j.salary_max, j.deadline, j.job_description, j.requirements, j.responsibilities";

    private static final String IS_EXPIRED = "(j.status = 'Open' AND j.deadline < CURRENT_DATE)";

    /** Vacancies in every status, for Employers and the Admin. */
    private static final String SELECT_FULL = SELECT_COLUMNS
            + ", j.company_id, j.posted_by, j.category_id, j.experience_required, j.education_required, j.openings, j.status,"
            + " DATE(j.created_at) AS posted_on, " + IS_EXPIRED + " AS expired"
            + " FROM jobs j"
            + " JOIN companies co ON co.company_id = j.company_id"
            + " LEFT JOIN job_categories c ON c.category_id = j.category_id";

    /** Vacancies of one company. */
    private static final String SELECT_OWN = SELECT_FULL + " WHERE j.company_id = ?";

    private static final String COUNT_BY_STATE =
            "SELECT j.status, " + IS_EXPIRED + " AS expired, COUNT(*)"
            + " FROM jobs j WHERE j.company_id = ? GROUP BY j.status, expired";

    private static final String INSERT =
            "INSERT INTO jobs (job_title, category_id, employment_type, location, openings, deadline, salary_min,"
            + " salary_max, job_description, responsibilities, requirements, experience_required,"
            + " education_required, status, company_id, posted_by)"
            + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'Pending Approval', ?, ?)";

    private static final String UPDATE =
            "UPDATE jobs SET job_title = ?, category_id = ?, employment_type = ?, location = ?, openings = ?,"
            + " deadline = ?, salary_min = ?, salary_max = ?, job_description = ?, responsibilities = ?,"
            + " requirements = ?, experience_required = ?, education_required = ?, status = ?"
            + " WHERE job_id = ? AND company_id = ? AND status <> 'Closed'";

    private static final String LOCK =
            "SELECT job_id FROM jobs WHERE job_id = ? FOR UPDATE";

    private static final String DECIDE =
            "UPDATE jobs SET status = ? WHERE job_id = ? AND status = 'Pending Approval'";

    private static final String CLOSE =
            "UPDATE jobs SET status = 'Closed'"
            + " WHERE job_id = ? AND company_id = ? AND status IN ('Pending Approval', 'Open')";

    /**
     * Finds open vacancies, newest first. Filters that are empty or null are
     * not applied.
     *
     * @param keyword part of the job title or company name (FR-10)
     * @param location part of the location (FR-11)
     * @param categoryId category to show (FR-11)
     * @param employmentType for example "Internship" (FR-11)
     * @param salaryMin lowest wanted salary in ETB (FR-11)
     * @param salaryMax highest wanted salary in ETB (FR-11)
     */
    public List<Job> findOpen(Connection con, String keyword, String location, Integer categoryId,
            String employmentType, Integer salaryMin, Integer salaryMax, int limit, int offset) throws SQLException {
        List<Object> values = new ArrayList<>();
        String sql = SELECT_COLUMNS + FROM_OPEN_JOBS
                + filters(keyword, location, categoryId, employmentType, salaryMin, salaryMax, values)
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
            String employmentType, Integer salaryMin, Integer salaryMax) throws SQLException {
        List<Object> values = new ArrayList<>();
        String sql = "SELECT COUNT(*)" + FROM_OPEN_JOBS
                + filters(keyword, location, categoryId, employmentType, salaryMin, salaryMax, values);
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

    /** Finds the vacancies of a company in every status, newest first. */
    public List<Job> findByCompany(Connection con, int companyId, int limit, int offset) throws SQLException {
        List<Job> jobs = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                SELECT_OWN + " ORDER BY j.created_at DESC, j.job_id DESC LIMIT ? OFFSET ?")) {
            bind(ps, List.of(companyId, limit, offset));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    jobs.add(mapFull(rs));
                }
            }
        }
        return jobs;
    }

    /** Finds a vacancy of this company, or returns null. */
    public Job findOwn(Connection con, int companyId, int jobId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT_OWN + " AND j.job_id = ?")) {
            bind(ps, List.of(companyId, jobId));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapFull(rs) : null;
            }
        }
    }

    /** Finds a vacancy of any company, or returns null. For the Admin. */
    public Job findById(Connection con, int jobId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SELECT_FULL + " WHERE j.job_id = ?")) {
            ps.setInt(1, jobId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapFull(rs) : null;
            }
        }
    }

    /** Finds the vacancies that wait for approval, longest waiting first. */
    public List<Job> findPending(Connection con, int limit, int offset) throws SQLException {
        List<Job> jobs = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(SELECT_FULL
                + " WHERE j.status = 'Pending Approval' ORDER BY j.updated_at, j.job_id LIMIT ? OFFSET ?")) {
            bind(ps, List.of(limit, offset));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    jobs.add(mapFull(rs));
                }
            }
        }
        return jobs;
    }

    public int countPending(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*) FROM jobs WHERE status = 'Pending Approval'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Approves or rejects a vacancy (FR-42). Returns false if it does not wait for approval. */
    public boolean decide(Connection con, int jobId, JobStatus decision) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DECIDE)) {
            bind(ps, List.of(decision.getDbValue(), jobId));
            return ps.executeUpdate() == 1;
        }
    }

    /** Counts a company's vacancies by {@link Job#getState()}. A state without vacancies gets 0. */
    public Map<String, Integer> countByState(Connection con, int companyId) throws SQLException {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String state : List.of("OPEN", "PENDING_APPROVAL", "REJECTED", "EXPIRED", "CLOSED")) {
            counts.put(state, 0);
        }
        try (PreparedStatement ps = con.prepareStatement(COUNT_BY_STATE)) {
            ps.setInt(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String state = rs.getBoolean("expired")
                            ? "EXPIRED" : JobStatus.fromDbValue(rs.getString(1)).name();
                    counts.put(state, rs.getInt(3));
                }
            }
        }
        return counts;
    }

    /** Saves a new vacancy as Pending Approval (FR-23) and returns its job_id. */
    public int insert(Connection con, int companyId, int postedBy, Job job) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            List<Object> values = values(job);
            values.add(companyId);
            values.add(postedBy);
            bind(ps, values);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Inserting the vacancy returned no generated id.");
                }
                return keys.getInt(1);
            }
        }
    }

    /**
     * Keeps others from changing a vacancy until the transaction ends, so a
     * decision about its saved version stays true.
     */
    public void lock(Connection con, int jobId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LOCK)) {
            ps.setInt(1, jobId);
            ps.executeQuery().close();
        }
    }

    /**
     * Saves a changed vacancy with the status of the given job. Returns false
     * if this company has no such vacancy or it is closed.
     */
    public boolean update(Connection con, int companyId, Job job) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE)) {
            List<Object> values = values(job);
            values.add(job.getStatus().getDbValue());
            values.add(job.getJobId());
            values.add(companyId);
            bind(ps, values);
            return ps.executeUpdate() == 1;
        }
    }

    /** Closes a vacancy (FR-25). Returns false if it is not the company's or cannot be closed. */
    public boolean close(Connection con, int companyId, int jobId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CLOSE)) {
            bind(ps, List.of(jobId, companyId));
            return ps.executeUpdate() == 1;
        }
    }

    /** The editable columns, in the order of INSERT and UPDATE. */
    private static List<Object> values(Job job) {
        List<Object> values = new ArrayList<>();
        values.add(job.getTitle());
        values.add(job.getCategoryId());
        values.add(job.getEmploymentType());
        values.add(job.getLocation());
        values.add(job.getOpenings());
        values.add(job.getDeadline());
        values.add(job.getSalaryMin());
        values.add(job.getSalaryMax());
        values.add(job.getDescription());
        values.add(job.getResponsibilities());
        values.add(job.getRequirements());
        values.add(job.getExperienceRequired());
        values.add(job.getEducationRequired());
        return values;
    }

    /**
     * Builds the extra conditions. Only placeholders go into the SQL, never user text.
     *
     * The salary range (FR-11) keeps a vacancy whose own range overlaps the
     * wanted one. A vacancy that gives only one salary figure is compared with
     * that figure. A vacancy without any salary is left out while a salary
     * filter is used, because nothing is known about its pay.
     */
    private static String filters(String keyword, String location, Integer categoryId,
            String employmentType, Integer salaryMin, Integer salaryMax, List<Object> values) {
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
        if (salaryMin != null) {
            sql.append(" AND COALESCE(j.salary_max, j.salary_min) >= ?");
            values.add(salaryMin);
        }
        if (salaryMax != null) {
            sql.append(" AND COALESCE(j.salary_min, j.salary_max) <= ?");
            values.add(salaryMax);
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

    /**
     * Open vacancies that this Job Seeker has not applied for yet, newest
     * first, with the minutes since publication. For the recommendations.
     */
    public List<Job> findOpenNotAppliedBy(Connection con, int seekerId, int limit) throws SQLException {
        return findWithAge(con, SELECT_COLUMNS + ", TIMESTAMPDIFF(MINUTE, j.created_at, NOW()) AS minutes_ago"
                + FROM_OPEN_JOBS
                + " AND NOT EXISTS (SELECT 1 FROM applications a WHERE a.job_id = j.job_id AND a.seeker_id = ?)"
                + " ORDER BY j.created_at DESC, j.job_id DESC LIMIT ?", seekerId, limit);
    }

    /** The newest open vacancies with the minutes since publication. For the activity of a member. */
    public List<Job> findNewestWithAge(Connection con, int limit) throws SQLException {
        return findWithAge(con, SELECT_COLUMNS + ", TIMESTAMPDIFF(MINUTE, j.created_at, NOW()) AS minutes_ago"
                + FROM_OPEN_JOBS + " ORDER BY j.created_at DESC, j.job_id DESC LIMIT ?", limit);
    }

    private static List<Job> findWithAge(Connection con, String sql, int... values) throws SQLException {
        List<Job> jobs = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) {
                ps.setInt(i + 1, values[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Job job = map(rs);
                    job.setMinutesAgo(Math.max(0, rs.getLong("minutes_ago")));
                    jobs.add(job);
                }
            }
        }
        return jobs;
    }

    private static Job mapFull(ResultSet rs) throws SQLException {
        Job job = map(rs);
        job.setCompanyId(rs.getInt("company_id"));
        job.setPostedBy(rs.getInt("posted_by"));
        job.setCategoryId(rs.getObject("category_id", Integer.class));
        job.setExperienceRequired(rs.getString("experience_required"));
        job.setEducationRequired(rs.getString("education_required"));
        job.setOpenings(rs.getInt("openings"));
        job.setStatus(JobStatus.fromDbValue(rs.getString("status")));
        job.setExpired(rs.getBoolean("expired"));
        job.setPostedOn(rs.getObject("posted_on", LocalDate.class));
        return job;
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
