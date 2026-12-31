package com.sirahub.dao;

import com.sirahub.model.JobCategory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database access for the job_categories table. */
public class JobCategoryDAO {

    private static final String FIND_ALL_WITH_OPEN_JOBS =
            "SELECT c.category_id, c.category_name, COUNT(j.job_id) AS open_jobs"
            + " FROM job_categories c"
            + " LEFT JOIN jobs j ON j.category_id = c.category_id AND " + JobDAO.IS_OPEN
            + " GROUP BY c.category_id, c.category_name"
            + " ORDER BY c.category_id";

    /** Returns every category with its number of open vacancies. */
    public List<JobCategory> findAllWithOpenJobs(Connection con) throws SQLException {
        List<JobCategory> categories = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(FIND_ALL_WITH_OPEN_JOBS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(new JobCategory(
                        rs.getInt("category_id"), rs.getString("category_name"), rs.getInt("open_jobs")));
            }
        }
        return categories;
    }

    /** True if there is a category with this id. */
    public boolean exists(Connection con, int categoryId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM job_categories WHERE category_id = ?")) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
