package com.sirahub.dao;

import com.sirahub.model.Company;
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

    private static final String FIND_BY_ID =
            "SELECT company_id, company_name, industry, description, website, email, phone, address, city, status"
            + " FROM companies WHERE company_id = ?";

    private static final String UPDATE =
            "UPDATE companies SET company_name = ?, industry = ?, description = ?, website = ?, email = ?,"
            + " phone = ?, address = ?, city = ? WHERE company_id = ?";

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

    /** Finds a company, or returns null. */
    public Company findById(Connection con, int companyId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_BY_ID)) {
            ps.setInt(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Company company = new Company();
                company.setCompanyId(rs.getInt("company_id"));
                company.setName(rs.getString("company_name"));
                company.setIndustry(rs.getString("industry"));
                company.setDescription(rs.getString("description"));
                company.setWebsite(rs.getString("website"));
                company.setEmail(rs.getString("email"));
                company.setPhone(rs.getString("phone"));
                company.setAddress(rs.getString("address"));
                company.setCity(rs.getString("city"));
                company.setSuspended(!"Active".equals(rs.getString("status")));
                return company;
            }
        }
    }

    /** Saves the company profile. The status belongs to the Admin and is not changed here. */
    public void update(Connection con, Company company) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE)) {
            ps.setString(1, company.getName());
            ps.setString(2, company.getIndustry());
            ps.setString(3, company.getDescription());
            ps.setString(4, company.getWebsite());
            ps.setString(5, company.getEmail());
            ps.setString(6, company.getPhone());
            ps.setString(7, company.getAddress());
            ps.setString(8, company.getCity());
            ps.setInt(9, company.getCompanyId());
            ps.executeUpdate();
        }
    }
}
