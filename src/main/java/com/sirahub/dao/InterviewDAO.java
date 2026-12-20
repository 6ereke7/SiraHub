package com.sirahub.dao;

import com.sirahub.model.Interview;
import com.sirahub.model.InterviewMode;
import com.sirahub.model.InterviewStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Database access for the interviews table. The queries for an HR Manager
 * always contain the id of the company, and the queries for a Job Seeker the
 * seeker's id, so nobody reaches the interviews of others (NFR-05).
 */
public class InterviewDAO {

    private static final String SELECT =
            "SELECT i.interview_id, i.application_id, j.job_title, co.company_name, u.full_name, i.interview_at,"
            + " i.interview_mode, i.location, i.meeting_link, i.interview_status";

    private static final String EVALUATION = ", i.evaluation_score, i.evaluation_notes";

    /** The evaluation is never read for a Job Seeker, so no page can show it by mistake. */
    private static final String NO_EVALUATION = ", NULL AS evaluation_score, NULL AS evaluation_notes";

    private static final String FROM =
            " FROM interviews i"
            + " JOIN applications a ON a.application_id = i.application_id"
            + " JOIN jobs j ON j.job_id = a.job_id"
            + " JOIN companies co ON co.company_id = j.company_id"
            + " JOIN users u ON u.user_id = a.seeker_id";

    /** Planned interviews first, the next one on top. Then the others, the latest on top. */
    private static final String ORDER =
            " ORDER BY i.interview_status = 'Scheduled' DESC,"
            + " CASE WHEN i.interview_status = 'Scheduled' THEN i.interview_at END,"
            + " i.interview_at DESC, i.interview_id DESC";

    private static final String INSERT =
            "INSERT INTO interviews (interview_at, interview_mode, location, meeting_link, application_id,"
            + " hr_manager_id, interview_status) VALUES (?, ?, ?, ?, ?, ?, 'Scheduled')";

    private static final String UPDATE =
            "UPDATE interviews SET interview_at = ?, interview_mode = ?, location = ?, meeting_link = ?"
            + " WHERE interview_id = ?";

    private static final String CANCEL_PLANNED =
            "UPDATE interviews SET interview_status = 'Cancelled'"
            + " WHERE application_id = ? AND interview_status = 'Scheduled'";

    private static final String EVALUATE =
            "UPDATE interviews SET interview_status = 'Completed', evaluation_score = ?, evaluation_notes = ?"
            + " WHERE interview_id = ?";

    /** Finds an interview for a vacancy of this company, or returns null. */
    public Interview findForCompany(Connection con, int companyId, int interviewId) throws SQLException {
        List<Interview> found = find(con, SELECT + EVALUATION + FROM
                + " WHERE j.company_id = ? AND i.interview_id = ?", companyId, interviewId);
        return found.isEmpty() ? null : found.get(0);
    }

    /** Finds all interviews of an application of this company, planned ones first. */
    public List<Interview> findByApplication(Connection con, int companyId, int applicationId) throws SQLException {
        return find(con, SELECT + EVALUATION + FROM + " WHERE j.company_id = ? AND i.application_id = ?" + ORDER,
                companyId, applicationId);
    }

    /** Finds the interviews of a company. With a status, only those. */
    public List<Interview> findByCompany(Connection con, int companyId, InterviewStatus status, int limit,
            int offset) throws SQLException {
        String sql = SELECT + EVALUATION + FROM + " WHERE j.company_id = ?" + condition(status) + ORDER
                + " LIMIT ? OFFSET ?";
        return status == null ? find(con, sql, companyId, limit, offset)
                : find(con, sql, companyId, status.getDbValue(), limit, offset);
    }

    public int countByCompany(Connection con, int companyId, InterviewStatus status) throws SQLException {
        String sql = "SELECT COUNT(*)" + FROM + " WHERE j.company_id = ?" + condition(status);
        return status == null ? count(con, sql, companyId) : count(con, sql, companyId, status.getDbValue());
    }

    /** Finds the interviews of a Job Seeker, without their evaluation (FR-19). */
    public List<Interview> findBySeeker(Connection con, int seekerId, int limit, int offset) throws SQLException {
        return find(con, SELECT + NO_EVALUATION + FROM + " WHERE a.seeker_id = ?" + ORDER + " LIMIT ? OFFSET ?",
                seekerId, limit, offset);
    }

    public int countBySeeker(Connection con, int seekerId) throws SQLException {
        return count(con, "SELECT COUNT(*)" + FROM + " WHERE a.seeker_id = ?", seekerId);
    }

    /** Saves a new interview as "Scheduled" (FR-33). */
    public void insert(Connection con, Interview interview, int hrManagerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            setAppointment(ps, interview);
            ps.setInt(5, interview.getApplicationId());
            ps.setInt(6, hrManagerId);
            ps.executeUpdate();
        }
    }

    /** Changes the appointment. The status stays "Scheduled" (FR-34). */
    public void update(Connection con, Interview interview) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UPDATE)) {
            setAppointment(ps, interview);
            ps.setInt(5, interview.getInterviewId());
            ps.executeUpdate();
        }
    }

    /** Cancels the planned interview of an application. Returns false if there is none. */
    public boolean cancelPlanned(Connection con, int applicationId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CANCEL_PLANNED)) {
            ps.setInt(1, applicationId);
            return ps.executeUpdate() > 0;
        }
    }

    /** Saves the score and notes, which completes the interview (FR-35). */
    public void evaluate(Connection con, int interviewId, int score, String notes) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(EVALUATE)) {
            ps.setInt(1, score);
            ps.setString(2, notes);
            ps.setInt(3, interviewId);
            ps.executeUpdate();
        }
    }

    private static String condition(InterviewStatus status) {
        return status == null ? "" : " AND i.interview_status = ?";
    }

    private static void setAppointment(PreparedStatement ps, Interview interview) throws SQLException {
        ps.setObject(1, interview.getStartsAt());
        ps.setString(2, interview.getMode().getDbValue());
        ps.setString(3, interview.getLocation());
        ps.setString(4, interview.getMeetingLink());
    }

    private static List<Interview> find(Connection con, String sql, Object... values) throws SQLException {
        List<Interview> interviews = new ArrayList<>();
        try (PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                interviews.add(map(rs));
            }
        }
        return interviews;
    }

    private static int count(Connection con, String sql, Object... values) throws SQLException {
        try (PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private static PreparedStatement prepare(Connection con, String sql, Object... values) throws SQLException {
        PreparedStatement ps = con.prepareStatement(sql);
        for (int i = 0; i < values.length; i++) {
            ps.setObject(i + 1, values[i]);
        }
        return ps;
    }

    private static Interview map(ResultSet rs) throws SQLException {
        Interview interview = new Interview();
        interview.setInterviewId(rs.getInt("interview_id"));
        interview.setApplicationId(rs.getInt("application_id"));
        interview.setJobTitle(rs.getString("job_title"));
        interview.setCompanyName(rs.getString("company_name"));
        interview.setSeekerName(rs.getString("full_name"));
        interview.setStartsAt(rs.getObject("interview_at", LocalDateTime.class));
        interview.setMode(InterviewMode.fromDbValue(rs.getString("interview_mode")));
        interview.setLocation(rs.getString("location"));
        interview.setMeetingLink(rs.getString("meeting_link"));
        interview.setStatus(InterviewStatus.fromDbValue(rs.getString("interview_status")));
        interview.setScore(rs.getObject("evaluation_score", Integer.class));
        interview.setNotes(rs.getString("evaluation_notes"));
        return interview;
    }
}
