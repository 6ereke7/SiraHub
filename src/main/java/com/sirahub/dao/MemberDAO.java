package com.sirahub.dao;

import com.sirahub.model.MemberCounts;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** What a reader may see of a professional profile, and what waits for a member. */
public class MemberDAO {

    private static final String APPLIED_TO =
            "SELECT 1 FROM applications a JOIN jobs j ON j.job_id = a.job_id"
            + " WHERE a.seeker_id = ? AND j.company_id = ? LIMIT 1";

    private static final String COUNTS =
            "SELECT (SELECT COUNT(*) FROM connections c JOIN users u ON u.user_id = c.requester_id"
            + " WHERE c.addressee_id = ? AND c.status = 'Pending' AND u.account_status = 'Active' AND u.hibernated_at IS NULL),"
            + " (SELECT COUNT(*) FROM messages m JOIN users s ON s.user_id = m.sender_id"
            + " WHERE m.recipient_id = ? AND m.read_at IS NULL AND s.account_status = 'Active' AND s.hibernated_at IS NULL),"
            + " (SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE)";

    /** Connection requests, unread messages and unread notifications of a member, in one query. */
    public MemberCounts counts(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNTS)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new MemberCounts(rs.getInt(1), rs.getInt(2), rs.getInt(3));
            }
        }
    }

    /** True if the Job Seeker applied to a vacancy of this company: then the company may see the contact details. */
    public boolean hasAppliedTo(Connection con, int seekerId, int companyId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(APPLIED_TO)) {
            ps.setInt(1, seekerId);
            ps.setInt(2, companyId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
