package com.sirahub.dao;

import com.sirahub.model.Job;
import com.sirahub.model.Notification;
import com.sirahub.model.NotificationTypes;
import com.sirahub.model.Rejection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Database access for the notifications table (FR-46). The jobs table has no
 * column for a rejection reason, so the reason is the message of the
 * notification to the Employer, and link_url says which vacancy it belongs to.
 */
public class NotificationDAO {

    private final NotificationSettingsDAO preferences = new NotificationSettingsDAO();

    /** Which notifications the list shows. */
    public enum Filter {
        ALL(""),
        UNREAD(" AND n.is_read = FALSE"),
        JOBS(" AND (n.title NOT LIKE 'notify.%' OR n.title IN (" + quoted(NotificationTypes.JOB_KEYS) + "))"),
        POSTS(" AND n.title IN (" + quoted(NotificationTypes.MY_POST_KEYS) + ")"),
        MENTIONS(" AND n.title = '" + NotificationTypes.MENTION_KEY + "'");

        final String condition;

        Filter(String condition) {
            this.condition = condition;
        }
    }

    /** The keys are constants of NotificationTypes, never text from a request. */
    private static String quoted(java.util.List<String> keys) {
        return String.join(",", keys.stream().map(k -> "'" + k + "'").toList());
    }

    /** The English title rejections were stored with before migration 008; still read for those old rejections. */
    private static final String REJECTION_TITLE = "Vacancy not approved";

    private static final String INSERT =
            "INSERT INTO notifications (user_id, actor_id, title, message, detail, link_url) VALUES (?, ?, ?, ?, ?, ?)";

    /** The reason of the latest rejection, from the permanent approval history (migration 008). */
    private static final String FIND_REVIEW_REJECTION =
            "SELECT note, DATE(reviewed_at) AS rejected_on FROM vacancy_reviews"
            + " WHERE job_id = ? AND decision = 'Rejected' ORDER BY reviewed_at DESC, review_id DESC LIMIT 1";

    /** Rejections made before migration 008 are only in the poster's notifications. */
    private static final String FIND_REJECTION =
            "SELECT message, DATE(created_at) AS rejected_on FROM notifications"
            + " WHERE user_id = ? AND link_url = ? AND title = ? ORDER BY notification_id DESC LIMIT 1";

    /**
     * Who hears about the Admin's decisions on a vacancy: whoever posted it (an Employer or an HR Manager), and
     * every active Employer of its company, each once.
     */
    private static final String VACANCY_RECIPIENTS =
            "SELECT user_id FROM users WHERE company_id = ? AND role = 'Employer' AND account_status = 'Active'"
            + " AND user_id <> ? ORDER BY user_id";

    /** The Admin approved the vacancy: it is public now. */
    public void insertApproved(Connection con, Job vacancy) throws SQLException {
        notifyVacancy(con, vacancy, NotificationTypes.VACANCY_APPROVED, null, vacancyPage(vacancy.getJobId()));
    }

    /** The Admin rejected the vacancy, with the reason. */
    public void insertRejection(Connection con, Job vacancy, String reason) throws SQLException {
        notifyVacancy(con, vacancy, NotificationTypes.VACANCY_REJECTED, reason, vacancyPage(vacancy.getJobId()));
    }

    /** The Admin closed the vacancy (FR-42). */
    public void insertClosedByAdmin(Connection con, Job vacancy) throws SQLException {
        notifyVacancy(con, vacancy, NotificationTypes.VACANCY_CLOSED, null, vacancyPage(vacancy.getJobId()));
    }

    /** The Admin opened the closed vacancy again. */
    public void insertReopenedByAdmin(Connection con, Job vacancy) throws SQLException {
        notifyVacancy(con, vacancy, NotificationTypes.VACANCY_REOPENED, null, vacancyPage(vacancy.getJobId()));
    }

    /** The Admin deleted the vacancy, with the Admin's reason if there is one. It has no page any more. */
    public void insertDeletedByAdmin(Connection con, Job vacancy, String reason) throws SQLException {
        notifyVacancy(con, vacancy,
                reason == null ? NotificationTypes.VACANCY_DELETED : NotificationTypes.VACANCY_DELETED_REASON,
                reason, "/employer/jobs");
    }

    /**
     * One notification of the Admin's decision for each recipient, stored as a text key ({0} the reason, {1} the
     * vacancy title), so each reads it in their own language. The callers hold the vacancy's row lock and change its status
     * in the same transaction, so a repeated or simultaneous request finds nothing to change and notifies nobody.
     */
    private void notifyVacancy(Connection con, Job vacancy, String titleKey, String reason, String page)
            throws SQLException {
        // The reason (up to 1,000 characters) goes in the TEXT column message, the title (up to 150) in detail.
        for (int userId : vacancyRecipients(con, vacancy.getCompanyId(), vacancy.getPostedBy())) {
            insertKeyedJobNews(con, userId, titleKey, reason == null ? "" : reason, vacancy.getTitle(), page);
        }
    }

    /** Whoever posted the vacancy (Employer or HR Manager), then the other active Employers of its company. */
    private java.util.List<Integer> vacancyRecipients(Connection con, int companyId, int postedBy) throws SQLException {
        java.util.List<Integer> recipients = new java.util.ArrayList<>();
        recipients.add(postedBy);
        try (PreparedStatement ps = con.prepareStatement(VACANCY_RECIPIENTS)) {
            ps.setInt(1, companyId);
            ps.setInt(2, postedBy);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    recipients.add(rs.getInt(1));
                }
            }
        }
        return recipients;
    }

    /**
     * An application was sent or withdrawn: tells whoever posted the vacancy and the company's other active
     * Employers, who can all see the company's applications. An HR Manager's link is changed to the HR page
     * when they open it (NotificationServlet).
     */
    public void insertApplicationNewsForCompany(Connection con, Job vacancy, int seekerId, int applicationId,
            String title, String message) throws SQLException {
        for (int userId : vacancyRecipients(con, vacancy.getCompanyId(), vacancy.getPostedBy())) {
            insertApplicationNews(con, userId, seekerId, applicationId, title, message);
        }
    }

    /** Tells the Employer about an application for one of their vacancies. */
    public void insertApplicationNews(Connection con, int employerId, int applicationId, String title,
            String message) throws SQLException {
        insertApplicationNews(con, employerId, 0, applicationId, title, message);
    }

    /** The same, naming the Job Seeker who applied or withdrew. */
    public void insertApplicationNews(Connection con, int employerId, int seekerId, int applicationId, String title,
            String message) throws SQLException {
        insertJobNews(con, employerId, seekerId, title, message, "/employer/application?id=" + applicationId);
    }

    /** Tells a Job Seeker about a change of their application or interview. */
    public void insertSeekerNews(Connection con, int seekerId, String title, String message, String page)
            throws SQLException {
        insertJobNews(con, seekerId, 0, title, message, page);
    }

    /** The same, naming the Employer or HR Manager who made the change. */
    public void insertSeekerNews(Connection con, int seekerId, int actorId, String title, String message, String page)
            throws SQLException {
        insertJobNews(con, seekerId, actorId, title, message, page);
    }

    /** Finds the latest rejection of a vacancy, or returns null. */
    public Rejection findLastRejection(Connection con, int employerId, int jobId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_REVIEW_REJECTION)) {
            ps.setInt(1, jobId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Rejection(rs.getString("note"), rs.getObject("rejected_on", LocalDate.class));
                }
            }
        }
        try (PreparedStatement ps = con.prepareStatement(FIND_REJECTION)) {
            ps.setInt(1, employerId);
            ps.setString(2, vacancyPage(jobId));
            ps.setString(3, REJECTION_TITLE);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? new Rejection(rs.getString("message"), rs.getObject("rejected_on", LocalDate.class)) : null;
            }
        }
    }

    /** The notifications of a user that they did not delete; %s is an extra condition. */
    private static final String FIND_PAGE =
            "SELECT n.notification_id, n.title, n.message, n.detail, n.link_url, n.is_read, n.actor_id,"
            + " TIMESTAMPDIFF(MINUTE, n.created_at, NOW()) AS minutes_ago,"
            + " a.full_name AS actor_name, a.account_status = 'Active' AND sp.photo_path IS NOT NULL AS actor_photo,"
            + " a.role AS actor_role,"
            + " a.account_status = 'Active' AND a.hibernated_at IS NULL AS actor_active,"
            + " EXISTS (SELECT 1 FROM connections c WHERE c.requester_id = n.actor_id AND c.addressee_id = n.user_id"
            + "   AND c.status = 'Pending') AS invite_waiting,"
            + " EXISTS (SELECT 1 FROM connections c WHERE c.status = 'Accepted' AND ((c.requester_id = n.actor_id"
            + "   AND c.addressee_id = n.user_id) OR (c.addressee_id = n.actor_id AND c.requester_id = n.user_id)))"
            + "   AS actor_connected,"
            + " EXISTS (SELECT 1 FROM member_follows f WHERE f.follower_id = n.user_id AND f.followee_id = n.actor_id)"
            + "   AS actor_followed"
            + " FROM notifications n LEFT JOIN users a ON a.user_id = n.actor_id"
            + " LEFT JOIN seeker_profiles sp ON sp.user_id = a.user_id"
            + " WHERE n.user_id = ? AND n.hidden_at IS NULL%s ORDER BY n.notification_id DESC LIMIT ? OFFSET ?";

    private static final String COUNT = "SELECT COUNT(*) FROM notifications n WHERE n.user_id = ? AND n.hidden_at IS NULL%s";

    private static final String FIND_LINK =
            "SELECT link_url FROM notifications WHERE user_id = ? AND notification_id = ? AND hidden_at IS NULL";

    private static final String HIDE =
            "UPDATE notifications SET hidden_at = NOW(), is_read = TRUE"
            + " WHERE user_id = ? AND notification_id = ? AND hidden_at IS NULL";

    private static final String MARK_UNREAD =
            "UPDATE notifications SET is_read = FALSE WHERE user_id = ? AND notification_id = ? AND hidden_at IS NULL";

    private static final String HAS_FROM =
            "SELECT 1 FROM notifications WHERE user_id = ? AND actor_id = ? AND title = ? AND link_url = ?"
            + " AND hidden_at IS NULL LIMIT 1";

    private static final String MARK_READ =
            "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND notification_id = ? AND is_read = FALSE";

    private static final String MARK_ALL_READ =
            "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE";

    private static final String MARK_LINK_READ =
            "UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND link_url = ? AND is_read = FALSE";

    private static final String HAS_UNREAD =
            "SELECT 1 FROM notifications WHERE user_id = ? AND title = ? AND link_url = ? AND is_read = FALSE"
            + " AND hidden_at IS NULL LIMIT 1";

    /**
     * Tells a member about the network or a message. The title is a message
     * key and the message is the name of the other member, so the page can
     * show it in the reader's language.
     */
    public void insertMemberNews(Connection con, int userId, int actorId, String titleKey, String otherName,
            String page) throws SQLException {
        insertMemberNews(con, userId, actorId, titleKey, otherName, null, page);
    }

    /**
     * The same with a detail shown after the name: the group, event, company
     * or new position. The member may have turned this type off in SiraHub, or
     * on by email, in Settings > Notifications.
     */
    public void insertMemberNews(Connection con, int userId, int actorId, String titleKey, String otherName,
            String detail, String page) throws SQLException {
        NotificationSettingsDAO.Choice choice = preferences.find(con, userId, NotificationTypes.typeOf(titleKey));
        if (choice.inApp()) {
            insert(con, userId, actorId, titleKey, otherName, detail, page);
        }
        if (choice.email()) {
            com.sirahub.service.NotificationMailer.queue(userId, titleKey, otherName, detail, page);
        }
    }

    /**
     * Recruitment news stored as a text key (title) with its two values (message, detail), so each reader sees it,
     * and gets the email, in their own language. Always shown in SiraHub, like other recruitment news.
     */
    private void insertKeyedJobNews(Connection con, int userId, String titleKey, String message, String detail,
            String page) throws SQLException {
        insert(con, userId, 0, titleKey, message, detail, page);
        if (preferences.find(con, userId, NotificationTypes.JOBS).email()) {
            com.sirahub.service.NotificationMailer.queue(userId, titleKey, message, detail, page);
        }
    }

    /** The Admin changed the member's role: the notification opens the new dashboard. */
    public void insertRoleChanged(Connection con, int userId, com.sirahub.model.Role role) throws SQLException {
        boolean employer = role == com.sirahub.model.Role.EMPLOYER;
        insertKeyedJobNews(con, userId, employer ? NotificationTypes.ROLE_EMPLOYER : NotificationTypes.ROLE_HR_MANAGER,
                "", "", employer ? "/employer" : "/hr");
    }

    /** Recruitment news is always shown in SiraHub; it is emailed too if the member chose so. */
    private void insertJobNews(Connection con, int userId, int actorId, String title, String message, String page)
            throws SQLException {
        insert(con, userId, actorId, title, message, null, page);
        if (preferences.find(con, userId, NotificationTypes.JOBS).email()) {
            com.sirahub.service.NotificationMailer.queue(userId, null, title, message, page);
        }
    }

    /**
     * Has the member already been told that this other member did this (liked
     * the same post, for example)? Then a like taken back and given again does
     * not notify twice. Deleted notifications do not count.
     */
    public boolean hasFrom(Connection con, int userId, int actorId, String titleKey, String page) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(HAS_FROM)) {
            ps.setInt(1, userId);
            ps.setInt(2, actorId);
            ps.setString(3, titleKey);
            ps.setString(4, page);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Deletes a notification from the user's list. Returns false if they have no such notification. */
    public boolean hide(Connection con, int userId, int notificationId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(HIDE)) {
            ps.setInt(1, userId);
            ps.setInt(2, notificationId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Marks one of the user's notifications unread again. Returns false if they have no such notification. */
    public boolean markUnread(Connection con, int userId, int notificationId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MARK_UNREAD)) {
            ps.setInt(1, userId);
            ps.setInt(2, notificationId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Is a notification with this title and page still unread? Then a new one would repeat it. */
    public boolean hasUnread(Connection con, int userId, String title, String page) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(HAS_UNREAD)) {
            ps.setInt(1, userId);
            ps.setString(2, title);
            ps.setString(3, page);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** One page of the user's notifications, newest first. */
    public List<Notification> findPage(Connection con, int userId, int limit, int offset) throws SQLException {
        return findPage(con, userId, false, limit, offset);
    }

    /** One page of the user's notifications, or only the unread ones, newest first. */
    public List<Notification> findPage(Connection con, int userId, boolean unreadOnly, int limit, int offset)
            throws SQLException {
        return findPage(con, userId, unreadOnly ? Filter.UNREAD : Filter.ALL, limit, offset);
    }

    /** One page of the notifications that the filter shows, newest first. */
    public List<Notification> findPage(Connection con, int userId, Filter filter, int limit, int offset)
            throws SQLException {
        List<Notification> list = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(String.format(FIND_PAGE, filter.condition))) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            ps.setInt(3, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setNotificationId(rs.getInt("notification_id"));
                    n.setTitle(rs.getString("title"));
                    n.setMessage(rs.getString("message"));
                    n.setLink(rs.getString("link_url"));
                    n.setRead(rs.getBoolean("is_read"));
                    n.setMinutesAgo(Math.max(0, rs.getLong("minutes_ago")));
                    n.setActorId(rs.getInt("actor_id"));
                    n.setActorName(rs.getString("actor_name"));
                    n.setActorPhoto(rs.getBoolean("actor_photo"));
                    n.setDetail(rs.getString("detail"));
                    String role = rs.getString("actor_role");
                    n.setActorRole(role == null ? null : com.sirahub.model.Role.fromDbValue(role));
                    n.setActorActive(rs.getBoolean("actor_active"));
                    n.setInviteWaiting(rs.getBoolean("invite_waiting"));
                    n.setActorConnected(rs.getBoolean("actor_connected"));
                    n.setActorFollowed(rs.getBoolean("actor_followed"));
                    list.add(n);
                }
            }
        }
        return list;
    }

    public int count(Connection con, int userId) throws SQLException {
        return count(con, userId, false);
    }

    public int count(Connection con, int userId, boolean unreadOnly) throws SQLException {
        return count(con, userId, unreadOnly ? Filter.UNREAD : Filter.ALL);
    }

    public int count(Connection con, int userId, Filter filter) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(String.format(COUNT, filter.condition))) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * Marks one notification of this user as read and returns its page. Returns
     * null if the user has no such notification, and "" if it has no page.
     */
    public String markRead(Connection con, int userId, int notificationId) throws SQLException {
        String link;
        try (PreparedStatement ps = con.prepareStatement(FIND_LINK)) {
            ps.setInt(1, userId);
            ps.setInt(2, notificationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                link = rs.getString(1);
            }
        }
        try (PreparedStatement ps = con.prepareStatement(MARK_READ)) {
            ps.setInt(1, userId);
            ps.setInt(2, notificationId);
            ps.executeUpdate();
        }
        return link == null ? "" : link;
    }

    /** Marks all notifications of this user as read and returns how many changed. */
    public int markAllRead(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MARK_ALL_READ)) {
            ps.setInt(1, userId);
            return ps.executeUpdate();
        }
    }

    /** Marks the user's notifications about one page as read, for example when the conversation is opened. */
    public void markPageRead(Connection con, int userId, String page) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MARK_LINK_READ)) {
            ps.setInt(1, userId);
            ps.setString(2, page);
            ps.executeUpdate();
        }
    }

    private static void insert(Connection con, int userId, int actorId, String title, String message, String detail,
            String page) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT)) {
            ps.setInt(1, userId);
            if (actorId == 0) {
                ps.setNull(2, java.sql.Types.INTEGER);
            } else {
                ps.setInt(2, actorId);
            }
            ps.setString(3, title);
            ps.setString(4, message);
            ps.setString(5, detail);
            ps.setString(6, page);
            ps.executeUpdate();
        }
    }

    /** The Employer's page of the vacancy, without the context path. */
    private static String vacancyPage(int jobId) {
        return "/employer/vacancy?id=" + jobId;
    }
}
