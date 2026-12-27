package com.sirahub.service;

import com.sirahub.dao.NotificationDAO;
import com.sirahub.model.NotificationPage;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;

/** The notification list of a member (Phase 4 of the expansion). Every change names the reader as owner. */
public class NotificationService {

    public static final int PAGE_SIZE = 20;

    private final NotificationDAO notificationDAO = new NotificationDAO();

    /** One page, newest first. A page past the end shows the last one. */
    public NotificationPage page(int userId, int page) throws SQLException {
        return page(userId, page, false);
    }

    /** One page of all notifications, or of the unread ones only. */
    public NotificationPage page(int userId, int page, boolean unreadOnly) throws SQLException {
        return page(userId, page, unreadOnly ? NotificationDAO.Filter.UNREAD : NotificationDAO.Filter.ALL);
    }

    /** One page of the notifications the filter shows (All, Unread, Jobs, My posts, Mentions). */
    public NotificationPage page(int userId, int page, NotificationDAO.Filter filter) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = notificationDAO.count(con, userId, filter);
            int pages = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
            int current = Math.min(Math.max(1, page), pages);
            return new NotificationPage(notificationDAO.findPage(con, userId, filter, PAGE_SIZE,
                    (current - 1) * PAGE_SIZE), current, pages, total);
        }
    }

    /** Unread notifications, for the badges that refresh themselves. */
    public int unread(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return notificationDAO.count(con, userId, NotificationDAO.Filter.UNREAD);
        }
    }

    /** Deletes one of the reader's notifications from their list. Returns false if it is not theirs. */
    public boolean delete(int userId, int notificationId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return notificationDAO.hide(con, userId, notificationId);
        }
    }

    /** Marks one of the reader's notifications unread again. Returns false if it is not theirs. */
    public boolean markUnread(int userId, int notificationId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return notificationDAO.markUnread(con, userId, notificationId);
        }
    }

    /** Marks one of the reader's notifications read. Returns its page, "" if none, or null if it is not theirs. */
    public String markRead(int userId, int notificationId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return notificationDAO.markRead(con, userId, notificationId);
        }
    }

    public int markAllRead(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return notificationDAO.markAllRead(con, userId);
        }
    }
}
