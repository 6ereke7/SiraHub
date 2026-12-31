package com.sirahub.service;

import com.sirahub.dao.JobCategoryDAO;
import com.sirahub.dao.JobDAO;
import com.sirahub.model.Job;
import com.sirahub.model.JobCategory;
import com.sirahub.model.JobPage;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/** Vacancy rules for public pages: only open vacancies are ever returned. */
public class JobService {

    /** Lists show at most 20 records per page (NFR-12). */
    static final int PAGE_SIZE = 20;

    private final JobDAO jobDAO = new JobDAO();
    private final JobCategoryDAO categoryDAO = new JobCategoryDAO();

    /** Returns the newest open vacancies. */
    public List<Job> findNewest(int limit) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return jobDAO.findOpen(con, null, null, null, null, null, null, limit, 0);
        }
    }

    /** Returns how many vacancies are open right now. */
    public int countOpen() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return jobDAO.countOpen(con, null, null, null, null, null, null);
        }
    }

    /** Returns how many companies have at least one open vacancy. */
    public int countHiringCompanies() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return jobDAO.countHiringCompanies(con);
        }
    }

    /**
     * Searches open vacancies. A page number outside the results is moved to
     * the nearest existing page.
     *
     * @param salaryMin lowest wanted salary in ETB, or null (FR-11)
     * @param salaryMax highest wanted salary in ETB, or null (FR-11)
     */
    public JobPage search(String keyword, String location, Integer categoryId, String employmentType,
            Integer salaryMin, Integer salaryMax, int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = jobDAO.countOpen(con, keyword, location, categoryId, employmentType, salaryMin, salaryMax);
            int pageCount = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
            int current = Math.min(Math.max(page, 1), pageCount);
            List<Job> jobs = jobDAO.findOpen(con, keyword, location, categoryId, employmentType,
                    salaryMin, salaryMax, PAGE_SIZE, (current - 1) * PAGE_SIZE);
            return new JobPage(jobs, total, current, pageCount);
        }
    }

    /** Returns all job categories with their number of open vacancies. */
    public List<JobCategory> findCategories() throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return categoryDAO.findAllWithOpenJobs(con);
        }
    }
}
