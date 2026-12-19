package com.sirahub.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Database access for the companies table.
 */
public class CompanyDAO {

    private static final String INSERT =
            "INSERT INTO companies (company_name) VALUES (?)";

    /**
     * Creates the company of a new Employer and returns its company_id. The
     * other columns keep their schema defaults until the Employer edits the
     * company profile (FR-20, FR-21).
     */
    public int insert(Connection con, String companyName) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, companyName);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Inserting the company returned no generated id.");
                }
                return keys.getInt(1);
            }
        }
    }
}
