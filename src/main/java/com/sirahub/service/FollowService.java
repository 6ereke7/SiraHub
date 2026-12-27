package com.sirahub.service;

import com.sirahub.dao.MemberFollowDAO;
import com.sirahub.dao.NotificationDAO;
import com.sirahub.model.NetworkMember;
import com.sirahub.util.DBConnection;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * Following members. Follow means seeing someone's posts; it needs no answer
 * and gives no other right (no messages, no contact details). Connecting is
 * NetworkService: a request the other member accepts.
 */
public class FollowService {

    public static final int LIST_LIMIT = 200;
    static final String FOLLOW_KEY = "notify.follow";

    public enum Outcome {
        FOLLOWED, UNFOLLOWED, NOT_ALLOWED
    }

    private final MemberFollowDAO followDAO = new MemberFollowDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();

    /**
     * Follows a member. Following yourself, an inactive member, or a member who
     * lets only connections follow them is not allowed. The member hears about
     * a new follower once.
     */
    public Outcome follow(int me, String myName, int otherId) throws SQLException {
        if (me == otherId) {
            return Outcome.NOT_ALLOWED;
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                if (!followDAO.canFollow(con, me, otherId)) {
                    con.rollback();
                    return Outcome.NOT_ALLOWED;
                }
                if (followDAO.follow(con, me, otherId)) {
                    String page = "/network/follows?tab=followers";
                    if (!notificationDAO.hasFrom(con, otherId, me, FOLLOW_KEY, page)) {
                        notificationDAO.insertMemberNews(con, otherId, me, FOLLOW_KEY, myName, page);
                    }
                }
                con.commit();
                return Outcome.FOLLOWED;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Stops following. Not following already is fine. */
    public Outcome unfollow(int me, int otherId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            followDAO.unfollow(con, me, otherId);
            return Outcome.UNFOLLOWED;
        }
    }

    public boolean isFollowing(int me, int otherId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return followDAO.isFollowing(con, me, otherId);
        }
    }

    public boolean canFollow(int me, int otherId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return me != otherId && followDAO.canFollow(con, me, otherId);
        }
    }

    /** Followers and following of a member, as counts: [followers, following]. */
    public int[] counts(int userId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return new int[] {followDAO.countFollowers(con, userId), followDAO.countFollowing(con, userId)};
        }
    }

    public List<NetworkMember> followers(int readerId, int memberId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return followDAO.findFollowers(con, readerId, memberId, LIST_LIMIT);
        }
    }

    public List<NetworkMember> following(int readerId, int memberId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return followDAO.findFollowing(con, readerId, memberId, LIST_LIMIT);
        }
    }

    /** People the reader may know, to connect with or follow. */
    public List<NetworkMember> suggestions(int readerId, int limit) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return followDAO.findSuggested(con, readerId, limit);
        }
    }
}
