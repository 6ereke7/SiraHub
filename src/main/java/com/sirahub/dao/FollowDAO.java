package com.sirahub.dao;

import com.sirahub.model.FollowedCompany;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Companies that Job Seekers follow. Only active companies are shown or can be followed. */
public class FollowDAO {

    /** Parameters: reader (for "followed"). */
    private static final String COMPANY_COLUMNS =
            "SELECT co.company_id, co.company_name, co.industry, co.city,"
            + " (SELECT COUNT(*) FROM company_follows f2 JOIN users fu ON fu.user_id = f2.user_id"
            + "  WHERE f2.company_id = co.company_id AND fu.account_status = 'Active' AND fu.hibernated_at IS NULL) AS followers,"
            + " (SELECT COUNT(*) FROM jobs j WHERE j.company_id = co.company_id AND " + JobDAO.IS_OPEN + ") AS open_jobs,"
            + " EXISTS (SELECT 1 FROM company_follows me WHERE me.company_id = co.company_id AND me.user_id = ?)"
            + " AS followed"
            + " FROM companies co";

    /** Parameters: reader, member, limit. */
    private static final String FOLLOWED = COMPANY_COLUMNS
            + " JOIN company_follows f ON f.company_id = co.company_id"
            + " WHERE f.user_id = ? AND co.status = 'Active' ORDER BY f.created_at DESC, co.company_id LIMIT ?";

    private static final String COUNT_FOLLOWED =
            "SELECT COUNT(*) FROM company_follows f JOIN companies co ON co.company_id = f.company_id"
            + " WHERE f.user_id = ? AND co.status = 'Active'";

    /** Active companies with open vacancies that the reader does not follow yet. Parameters: reader, reader, limit. */
    private static final String SUGGESTED = "SELECT * FROM (" + COMPANY_COLUMNS
            + " WHERE co.status = 'Active' AND NOT EXISTS"
            + " (SELECT 1 FROM company_follows f WHERE f.company_id = co.company_id AND f.user_id = ?)) s"
            + " WHERE s.open_jobs > 0 ORDER BY s.open_jobs DESC, s.company_name, s.company_id LIMIT ?";

    private static final String FOLLOW =
            "INSERT IGNORE INTO company_follows (user_id, company_id)"
            + " SELECT ?, company_id FROM companies WHERE company_id = ? AND status = 'Active'";

    private static final String UNFOLLOW = "DELETE FROM company_follows WHERE user_id = ? AND company_id = ?";

    private static final String IS_ACTIVE = "SELECT 1 FROM companies WHERE company_id = ? AND status = 'Active'";

    public List<FollowedCompany> findFollowed(Connection con, int readerId, int memberId, int limit)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FOLLOWED)) {
            ps.setInt(1, readerId);
            ps.setInt(2, memberId);
            ps.setInt(3, limit);
            return list(ps);
        }
    }

    public int countFollowed(Connection con, int memberId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT_FOLLOWED)) {
            ps.setInt(1, memberId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public List<FollowedCompany> findSuggested(Connection con, int readerId, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SUGGESTED)) {
            ps.setInt(1, readerId);
            ps.setInt(2, readerId);
            ps.setInt(3, limit);
            return list(ps);
        }
    }

    /** Returns false if there is no such active company. Following twice changes nothing. */
    public boolean follow(Connection con, int userId, int companyId) throws SQLException {
        if (!isActive(con, companyId)) {
            return false;
        }
        try (PreparedStatement ps = con.prepareStatement(FOLLOW)) {
            ps.setInt(1, userId);
            ps.setInt(2, companyId);
            ps.executeUpdate();
            return true;
        }
    }

    /** Returns false if the user did not follow the company. */
    public boolean unfollow(Connection con, int userId, int companyId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UNFOLLOW)) {
            ps.setInt(1, userId);
            ps.setInt(2, companyId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Active Job Seekers who follow the company: they hear about its new vacancies. */
    public List<Integer> findFollowerIds(Connection con, int companyId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT f.user_id FROM company_follows f JOIN users u ON u.user_id = f.user_id"
                + " WHERE f.company_id = ? AND u.account_status = 'Active' AND u.hibernated_at IS NULL"
                + " AND u.role = 'Job Seeker' LIMIT 5000")) {
            ps.setInt(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    private static boolean isActive(Connection con, int companyId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(IS_ACTIVE)) {
            ps.setInt(1, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static List<FollowedCompany> list(PreparedStatement ps) throws SQLException {
        List<FollowedCompany> companies = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                FollowedCompany c = new FollowedCompany();
                c.setCompanyId(rs.getInt("company_id"));
                c.setName(rs.getString("company_name"));
                c.setIndustry(rs.getString("industry"));
                c.setCity(rs.getString("city"));
                c.setFollowers(rs.getInt("followers"));
                c.setOpenJobs(rs.getInt("open_jobs"));
                c.setFollowed(rs.getBoolean("followed"));
                companies.add(c);
            }
        }
        return companies;
    }
}
