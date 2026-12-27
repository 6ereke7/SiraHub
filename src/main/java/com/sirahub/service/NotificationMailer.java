package com.sirahub.service;

import com.sirahub.util.AppSettings;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Emails a notification to a member who turned on email for its type in
 * Settings > Notifications. Sent in the background, so a slow or missing mail
 * server never holds up the action that caused the notification; a failure is
 * only logged, because the notification itself is already in SiraHub.
 */
public final class NotificationMailer {

    private static final Logger LOG = Logger.getLogger(NotificationMailer.class.getName());
    private static final MailService MAIL = new MailService();

    /** Closed and hibernated accounts get no email. Columns: email, language. */
    private static final String RECIPIENT =
            "SELECT u.email, COALESCE(s.email_language, s.language, 'en') AS lang FROM users u"
            + " LEFT JOIN user_settings s ON s.user_id = u.user_id"
            + " WHERE u.user_id = ? AND u.account_status = 'Active' AND u.hibernated_at IS NULL AND u.closed_at IS NULL";

    private NotificationMailer() {
    }

    /** True if SiraHub can send email at all; otherwise Settings offers no email choice. */
    public static boolean isAvailable() {
        return MAIL.isConfigured() && !AppSettings.get("site.url").isEmpty();
    }

    /**
     * Sends the notification by email in the background.
     *
     * @param titleKey a message key such as notify.like, or null for recruitment news in English
     * @param name     the member's name (or the English title of recruitment news)
     * @param detail   a group, event, company or position, or null
     * @param page     the page of SiraHub it is about, or null
     */
    public static void queue(int userId, String titleKey, String name, String detail, String page) {
        if (!isAvailable()) {
            return;
        }
        Thread.startVirtualThread(() -> send(userId, titleKey, name, detail, page));
    }

    private static void send(int userId, String titleKey, String name, String detail, String page) {
        String email;
        String lang;
        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(RECIPIENT)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return;
                }
                email = rs.getString("email");
                lang = rs.getString("lang");
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Notification email not sent, user_id=" + userId, e);
            return;
        }
        ResourceBundle messages = ResourceBundle.getBundle("i18n.messages", Locale.of(lang));
        String what = titleKey == null
                ? name + (detail == null ? "" : " " + detail)
                : MessageFormat.format(messages.getString(titleKey), name, detail == null ? "" : detail);
        String link = page == null ? "" : AppSettings.get("site.url").replaceAll("/+$", "") + page;
        String text = MessageFormat.format(messages.getString("notify.mail.text"), what, link,
                AppSettings.get("site.url").replaceAll("/+$", "") + "/settings/notifications");
        try (MailService.Connection mail = MAIL.connect()) {
            mail.send(email, MessageFormat.format(messages.getString("notify.mail.subject"), what), text);
            LOG.info("Notification email sent, user_id=" + userId);
        } catch (MailException e) {
            LOG.log(Level.WARNING, "Notification email not sent, user_id=" + userId, e);
        }
    }
}
