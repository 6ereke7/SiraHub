package com.sirahub.service;

import com.sirahub.dao.CompanyDAO;
import com.sirahub.dao.JobCategoryDAO;
import com.sirahub.dao.JobDAO;
import com.sirahub.model.Company;
import com.sirahub.model.Job;
import com.sirahub.model.JobPage;
import com.sirahub.util.DBConnection;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The vacancies of one company, for its Employer (FR-23 to FR-25). Every
 * method takes the company id from the Employer's own account, and every
 * query uses it, so nobody reaches the vacancies of another company (NFR-05).
 */
public class VacancyService {

    /** The same values as jobs.employment_type in the database. */
    public static final List<String> EMPLOYMENT_TYPES =
            List.of("Full-time", "Part-time", "Contract", "Internship");

    /** A long text still fits the TEXT columns in Amharic, which needs 3 bytes a letter. */
    static final int MAX_TEXT_LENGTH = 5000;

    private static final int MAX_OPENINGS = 9999;

    /** Largest value of the DECIMAL(10,2) salary columns. */
    private static final BigDecimal MAX_SALARY = new BigDecimal("99999999.99");

    private final JobDAO jobDAO = new JobDAO();
    private final JobCategoryDAO categoryDAO = new JobCategoryDAO();
    private final CompanyDAO companyDAO = new CompanyDAO();

    /** Returns one page of the company's vacancies, newest first. */
    public JobPage findPage(int companyId, int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = 0;
            for (int count : jobDAO.countByState(con, companyId).values()) {
                total += count;
            }
            int pageCount = Math.max(1, (total + JobService.PAGE_SIZE - 1) / JobService.PAGE_SIZE);
            int current = Math.min(Math.max(page, 1), pageCount);
            List<Job> jobs = jobDAO.findByCompany(con, companyId, JobService.PAGE_SIZE,
                    (current - 1) * JobService.PAGE_SIZE);
            return new JobPage(jobs, total, current, pageCount);
        }
    }

    /** Counts the company's vacancies by {@link Job#getState()}. */
    public Map<String, Integer> countByState(int companyId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return jobDAO.countByState(con, companyId);
        }
    }

    /** Returns the vacancy, or null if this company has no such vacancy. */
    public Job find(int companyId, int jobId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return jobDAO.findOwn(con, companyId, jobId);
        }
    }

    /**
     * Saves a new vacancy, which waits for the Admin's approval.
     *
     * @return the new job_id, or 0 if the company is suspended
     */
    public int create(int companyId, int userId, Map<String, String> input)
            throws ValidationException, SQLException {
        try (Connection con = DBConnection.getConnection()) {
            Job job = read(con, input);
            return isSuspended(con, companyId) ? 0 : jobDAO.insert(con, companyId, userId, job);
        }
    }

    /**
     * Saves changes to a vacancy. A changed vacancy waits for approval again,
     * so nothing appears in public that the Admin has not seen. Saving without
     * a change keeps the status. A closed vacancy cannot be changed.
     *
     * @return false if the vacancy cannot be changed
     */
    public boolean update(int companyId, int jobId, Map<String, String> input)
            throws ValidationException, SQLException {
        try (Connection con = DBConnection.getConnection()) {
            Job saved = jobDAO.findOwn(con, companyId, jobId);
            if (saved == null || !saved.isEditable() || isSuspended(con, companyId)) {
                return false;
            }
            Job changed = read(con, input);
            changed.setJobId(jobId);
            return toForm(changed).equals(toForm(saved)) || jobDAO.update(con, companyId, changed);
        }
    }

    /**
     * Closes a vacancy that waits for approval or is open (FR-25).
     *
     * @return false if there is nothing to close
     */
    public boolean close(int companyId, int jobId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return jobDAO.close(con, companyId, jobId);
        }
    }

    /** The saved values as form fields. */
    public Map<String, String> toForm(Job job) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("title", job.getTitle());
        form.put("category", job.getCategoryId() == null ? null : String.valueOf(job.getCategoryId()));
        form.put("type", job.getEmploymentType());
        form.put("location", job.getLocation());
        form.put("openings", String.valueOf(job.getOpenings()));
        form.put("deadline", String.valueOf(job.getDeadline()));
        form.put("salaryMin", plain(job.getSalaryMin()));
        form.put("salaryMax", plain(job.getSalaryMax()));
        form.put("description", job.getDescription());
        form.put("responsibilities", job.getResponsibilities());
        form.put("requirements", job.getRequirements());
        form.put("experience", job.getExperienceRequired());
        form.put("education", job.getEducationRequired());
        return form;
    }

    private boolean isSuspended(Connection con, int companyId) throws SQLException {
        Company company = companyDAO.findById(con, companyId);
        return company == null || company.isSuspended();
    }

    /** Checks every field and reports all problems at once. */
    private Job read(Connection con, Map<String, String> input) throws ValidationException, SQLException {
        FormInput form = new FormInput(input);
        Job job = new Job();
        job.setTitle(form.line("title", 150, true));
        job.setLocation(form.line("location", 150, false));
        job.setExperienceRequired(form.line("experience", 100, false));
        job.setEducationRequired(form.line("education", 100, false));
        job.setDescription(form.text("description", MAX_TEXT_LENGTH, true));
        job.setResponsibilities(form.text("responsibilities", MAX_TEXT_LENGTH, false));
        job.setRequirements(form.text("requirements", MAX_TEXT_LENGTH, false));

        String type = input.get("type");
        if (type == null || !EMPLOYMENT_TYPES.contains(type)) {
            form.error("type", "error.type");
        }
        job.setEmploymentType(type);

        String category = form.line("category", 10, false);
        if (category != null) {
            Integer categoryId = wholeNumber(category);
            if (categoryId == null || !categoryDAO.exists(con, categoryId)) {
                form.error("category", "error.category");
            }
            job.setCategoryId(categoryId);
        }

        Integer openings = wholeNumber(form.line("openings", 10, true));
        if (openings == null || openings < 1 || openings > MAX_OPENINGS) {
            form.error("openings", "error.openings");
        } else {
            job.setOpenings(openings);
        }

        job.setDeadline(deadline(form));
        job.setSalaryMin(salary(form, "salaryMin"));
        job.setSalaryMax(salary(form, "salaryMax"));
        if (job.getSalaryMin() != null && job.getSalaryMax() != null
                && job.getSalaryMin().compareTo(job.getSalaryMax()) > 0) {
            form.error("salaryMax", "error.salary.order");
        }
        form.throwIfInvalid();
        return job;
    }

    private static LocalDate deadline(FormInput form) {
        String value = form.line("deadline", 10, true);
        if (value == null) {
            return null;
        }
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.isBefore(LocalDate.now())) {
                form.error("deadline", "error.deadline.past");
            }
            return date;
        } catch (DateTimeParseException e) {
            form.error("deadline", "error.deadline");
            return null;
        }
    }

    /** An amount in Birr. Commas between the thousands are allowed. */
    private static BigDecimal salary(FormInput form, String field) {
        String value = form.line(field, 20, false);
        if (value == null) {
            return null;
        }
        String digits = value.replace(",", "");
        if (!digits.matches("[0-9]{1,10}(\\.[0-9]{1,2})?") || new BigDecimal(digits).compareTo(MAX_SALARY) > 0) {
            form.error(field, "error.salary");
            return null;
        }
        return new BigDecimal(digits);
    }

    private static Integer wholeNumber(String value) {
        return value != null && value.matches("[0-9]{1,9}") ? Integer.valueOf(value) : null;
    }

    /** 15000.00 becomes 15000, and 15000.50 stays as it is. */
    private static String plain(BigDecimal amount) {
        if (amount == null) {
            return null;
        }
        return amount.stripTrailingZeros().scale() <= 0
                ? amount.toBigInteger().toString() : amount.setScale(2).toPlainString();
    }
}
