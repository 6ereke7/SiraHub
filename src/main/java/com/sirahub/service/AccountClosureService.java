package com.sirahub.service;

import com.sirahub.dao.AccountClosureDAO;
import com.sirahub.dao.ApplicationDAO;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Settings > Close account, for Job Seekers. Accounts of Employers and HR
 * Managers belong to a company and are closed by an administrator.
 *
 * Deleted: profile, photo, cover, CV, posts, likes, comments, reposts,
 * connections, conversations, notifications, followed companies, statistics
 * and settings. Kept: the applications and their interviews, as the
 * companies' records, under the name "Closed account".
 */
public class AccountClosureService {

    private static final Logger LOG = Logger.getLogger(AccountClosureService.class.getName());

    private final AccountClosureDAO closureDAO = new AccountClosureDAO();
    private final ApplicationDAO applicationDAO = new ApplicationDAO();

    /**
     * Closes the account after checking the password and the confirmation box.
     * The caller signs the member out.
     *
     * @return false if the account cannot be closed here (not a Job Seeker, or closed already)
     */
    public boolean close(int userId, String password, boolean confirmed) throws ValidationException, SQLException {
        if (!confirmed) {
            throw new ValidationException(Map.of("confirm", "settings.close.confirm.required"));
        }
        SettingsService.checkPassword(userId, password);
        AccountClosureDAO.Files files;
        boolean keepCv;
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                files = closureDAO.files(con, userId);
                keepCv = files.cv() != null && applicationDAO.usesCv(con, userId, files.cv());
                if (!closureDAO.close(con, userId)) {
                    con.rollback();
                    return false;
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
        // The files go after the commit: if the database had failed, they would still be needed.
        if (files.photo() != null) {
            PhotoStorage.delete(files.photo());
        }
        if (files.cover() != null) {
            PhotoStorage.deleteCover(files.cover());
        }
        if (files.cv() != null && !keepCv) {
            CvStorage.delete(files.cv());
        }
        files.postMedia().forEach(PostMediaStorage::delete);
        files.attachments().forEach(MessageFileStorage::delete);
        files.eventBanners().forEach(banner -> PostMediaStorage.deleteIn(banner, "events"));
        LOG.info("Account closed by the member, user_id=" + userId);
        return true;
    }
}
