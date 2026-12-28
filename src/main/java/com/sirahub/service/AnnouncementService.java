package com.sirahub.service;

import com.sirahub.dao.AdminDAO;
import com.sirahub.dao.AnnouncementDAO;
import com.sirahub.dao.AnnouncementDAO.Announcement;
import com.sirahub.model.Role;
import com.sirahub.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Admin's announcements to all members or to one role (FR-45). Sending
 * saves the announcement and a notification for each member it reaches in one
 * transaction, so either all of it is kept or none.
 */
public class AnnouncementService {

    public static final int MAX_SUBJECT = 150;
    public static final int MAX_TEXT = 2000;

    /** Who an announcement can go to: ALL or one of the member roles. */
    public static final List<String> AUDIENCES = List.of("ALL", Role.JOB_SEEKER.name(), Role.EMPLOYER.name(),
            Role.HR_MANAGER.name(), Role.ADMIN.name());

    private final AnnouncementDAO dao = new AnnouncementDAO();

    /**
     * Sends the announcement and returns how many members it reached.
     *
     * @throws ValidationException when the audience, subject or text is missing or too long
     */
    public int send(int adminId, String audience, String subject, String text)
            throws ValidationException, SQLException {
        Map<String, String> errors = new LinkedHashMap<>();
        String title = subject == null ? "" : subject.strip();
        String body = text == null ? "" : text.strip();
        if (audience == null || !AUDIENCES.contains(audience)) {
            errors.put("audience", "error.announce.audience");
        }
        // Titles starting with "notify." are message keys of SiraHub's own notifications.
        if (title.isEmpty() || title.startsWith("notify.")) {
            errors.put("subject", "error.announce.subject");
        } else if (title.length() > MAX_SUBJECT) {
            errors.put("subject", "error.announce.subject.long");
        }
        if (body.isEmpty()) {
            errors.put("text", "error.announce.text");
        } else if (body.length() > MAX_TEXT) {
            errors.put("text", "error.announce.text.long");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        Role role = "ALL".equals(audience) ? null : Role.valueOf(audience);
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int reached = dao.send(con, adminId, role, title, body);
                con.commit();
                return reached;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Every announcement, for the Admin. */
    public AdminDAO.Page<Announcement> all(int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.findAll(con, page);
        }
    }

    /** The announcements meant for members of this role. */
    public AdminDAO.Page<Announcement> forRole(Role role, int page) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return dao.findFor(con, role, page);
        }
    }
}
