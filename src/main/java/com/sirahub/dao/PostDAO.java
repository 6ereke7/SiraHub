package com.sirahub.dao;

import com.sirahub.model.Post;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Updates and articles of members. A reader sees their own posts and those of
 * the members they are connected with, and only while the author's account is
 * active (the same members as in the network). A repost is a post of its own
 * that shows another post: the reader sees it like any post of the member who
 * reposted, and through it the original.
 */
public class PostDAO {

    /** The author is the reader, a connection, or followed by the reader. Parameters: reader x4. */
    private static final String READABLE = readable("p");

    /** An active member of the network, under the given table alias. */
    static String active(String alias) {
        return " " + alias + ".account_status = 'Active' AND " + alias + ".hibernated_at IS NULL AND "
                + alias + ".role IN ('Job Seeker', 'Employer', 'HR Manager')";
    }

    /**
     * The author of the post under this alias is the reader, a connection, or a
     * member the reader follows who lets everyone follow them. Parameters: reader x4.
     */
    private static String readable(String alias) {
        return " AND (" + alias + ".user_id = ? OR EXISTS (SELECT 1 FROM connections c WHERE c.status = 'Accepted'"
                + " AND ((c.requester_id = ? AND c.addressee_id = " + alias + ".user_id)"
                + " OR (c.addressee_id = ? AND c.requester_id = " + alias + ".user_id)))"
                + " OR EXISTS (SELECT 1 FROM member_follows mf WHERE mf.follower_id = ? AND mf.followee_id = "
                + alias + ".user_id AND NOT EXISTS (SELECT 1 FROM user_settings us WHERE us.user_id = "
                + alias + ".user_id AND us.profile_visibility = 'Connections')))";
    }

    /** Posts in a group's discussion are shown in the group only. */
    private static final String NOT_GROUP = " AND p.group_id IS NULL";

    /** The reader may read posts of this group: it is public, or the reader is a member. Parameter: reader. */
    static final String GROUP_READABLE =
            " EXISTS (SELECT 1 FROM member_groups g WHERE g.group_id = p.group_id AND (g.privacy = 'Public'"
            + " OR EXISTS (SELECT 1 FROM group_members gm WHERE gm.group_id = g.group_id AND gm.user_id = ?"
            + " AND gm.status = 'Member')))";

    /** A repost is shown only while the author of the original is still active. */
    private static final String ORIGINAL_ACTIVE =
            " AND (p.repost_of IS NULL OR EXISTS (SELECT 1 FROM posts o JOIN users ou ON ou.user_id = o.user_id"
            + " WHERE o.post_id = p.repost_of AND" + active("ou") + "))";

    private static final String POST_COLUMNS =
            ConnectionDAO.MEMBER_COLUMNS + ", p.post_id, p.kind, p.title, p.body, p.media_type, p.repost_of, p.group_id,"
            + " TIMESTAMPDIFF(MINUTE, p.created_at, NOW()) AS minutes_ago"
            + ConnectionDAO.MEMBER_JOINS + " JOIN posts p ON p.user_id = u.user_id"
            + " WHERE" + ConnectionDAO.IN_NETWORK;

    private static final String FEED =
            POST_COLUMNS + ORIGINAL_ACTIVE + NOT_GROUP + READABLE + " ORDER BY p.created_at DESC, p.post_id DESC LIMIT ? OFFSET ?";

    /**
     * Settings > Feed: "Most relevant" puts posts with more likes, comments and
     * reposts first, and lets them fade with age (a time-decay score). A repost
     * counts with the reactions of its original. Newest first among equals.
     */
    private static final String FEED_RELEVANT =
            POST_COLUMNS + ORIGINAL_ACTIVE + NOT_GROUP + READABLE
            + " ORDER BY (1 + (SELECT COUNT(*) FROM post_likes l WHERE l.post_id = IFNULL(p.repost_of, p.post_id))"
            + " + 2 * (SELECT COUNT(*) FROM post_comments pc WHERE pc.post_id = IFNULL(p.repost_of, p.post_id))"
            + " + 2 * (SELECT COUNT(*) FROM posts r WHERE r.repost_of = IFNULL(p.repost_of, p.post_id)))"
            + " / POW(TIMESTAMPDIFF(HOUR, p.created_at, NOW()) + 2, 1.5) DESC,"
            + " p.created_at DESC, p.post_id DESC LIMIT ? OFFSET ?";

    /** Only the posts of the reader's connections, for the activity on the dashboard. */
    private static final String OF_CONNECTIONS =
            POST_COLUMNS + ORIGINAL_ACTIVE + NOT_GROUP + " AND p.user_id <> ?" + READABLE
            + " ORDER BY p.created_at DESC, p.post_id DESC LIMIT ?";

    private static final String COUNT =
            "SELECT COUNT(*) FROM posts p JOIN users u ON u.user_id = p.user_id WHERE"
            + ConnectionDAO.IN_NETWORK + ORIGINAL_ACTIVE + NOT_GROUP + READABLE;

    /** The posts of one author that the reader may see. Parameters: author, reader x4, limit, offset. */
    private static final String BY_AUTHOR =
            POST_COLUMNS + ORIGINAL_ACTIVE + NOT_GROUP + " AND p.user_id = ?" + READABLE
            + " ORDER BY p.created_at DESC, p.post_id DESC LIMIT ? OFFSET ?";

    private static final String COUNT_BY_AUTHOR =
            "SELECT COUNT(*) FROM posts p JOIN users u ON u.user_id = p.user_id WHERE"
            + ConnectionDAO.IN_NETWORK + ORIGINAL_ACTIVE + NOT_GROUP + " AND p.user_id = ?" + READABLE;

    /**
     * The post exists, its author is active, and the reader may read it: it is
     * theirs, a connection's or a followed member's, or a member the reader may
     * read reposted it. A post of a group: the group is public or the reader is
     * a member. Returns the original of a repost (NULL for an original).
     * Parameters: post, reader x4, reader x4, reader.
     */
    private static final String CAN_READ =
            "SELECT p.repost_of FROM posts p JOIN users u ON u.user_id = p.user_id"
            + " WHERE p.post_id = ? AND" + ConnectionDAO.IN_NETWORK + ORIGINAL_ACTIVE
            + " AND ((p.group_id IS NULL AND (TRUE" + READABLE
            + " OR EXISTS (SELECT 1 FROM posts r JOIN users ru ON ru.user_id = r.user_id"
            + " WHERE r.repost_of = p.post_id AND" + active("ru") + readable("r") + ")))"
            + " OR (p.group_id IS NOT NULL AND" + GROUP_READABLE + "))";

    /** Likes and comments: anyone who reads a feed post; only members in a group. Parameters: post, reader. */
    private static final String MAY_REACT =
            "SELECT 1 FROM posts p WHERE p.post_id = ? AND (p.group_id IS NULL OR EXISTS (SELECT 1 FROM group_members gm"
            + " WHERE gm.group_id = p.group_id AND gm.user_id = ? AND gm.status = 'Member'))";

    /** The posts of a group, newest first. Parameters: group, limit, offset. */
    private static final String GROUP_POSTS =
            POST_COLUMNS + " AND p.group_id = ? ORDER BY p.created_at DESC, p.post_id DESC LIMIT ? OFFSET ?";

    private static final String COUNT_GROUP_POSTS =
            "SELECT COUNT(*) FROM posts p JOIN users u ON u.user_id = p.user_id WHERE"
            + ConnectionDAO.IN_NETWORK + " AND p.group_id = ?";

    private static final String ONE = POST_COLUMNS + " AND p.post_id = ?";

    private static final String MEDIA =
            "SELECT media_type, media_path FROM posts WHERE post_id = ? AND media_path IS NOT NULL";

    private static final String INSERT =
            "INSERT INTO posts (user_id, kind, title, body, media_type, media_path, group_id) VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String INSERT_REPOST =
            "INSERT IGNORE INTO posts (user_id, kind, body, repost_of)"
            + " SELECT ?, 'Update', '', post_id FROM posts WHERE post_id = ? AND group_id IS NULL AND repost_of IS NULL";

    private static final String DELETE_REPOST =
            "DELETE FROM posts WHERE user_id = ? AND repost_of = ?";

    private static final String AUTHOR = "SELECT user_id FROM posts WHERE post_id = ?";

    private static final String LOCK_OWN =
            "SELECT media_path FROM posts WHERE post_id = ? AND user_id = ? FOR UPDATE";

    private static final String DELETE =
            "DELETE FROM posts WHERE post_id = ? AND user_id = ?";

    /** Counts of each post, and what the reader did. Only active members count. */
    private static final String STATS =
            "SELECT p.post_id,"
            + " (SELECT COUNT(*) FROM post_likes l JOIN users lu ON lu.user_id = l.user_id"
            + "   WHERE l.post_id = p.post_id AND" + active("lu") + ") AS likes,"
            + " (SELECT COUNT(*) FROM post_comments pc JOIN users cu ON cu.user_id = pc.user_id"
            + "   WHERE pc.post_id = p.post_id AND" + active("cu") + ") AS comments,"
            + " (SELECT COUNT(*) FROM posts r JOIN users ru ON ru.user_id = r.user_id"
            + "   WHERE r.repost_of = p.post_id AND" + active("ru") + ") AS reposts,"
            + " EXISTS (SELECT 1 FROM post_likes l WHERE l.post_id = p.post_id AND l.user_id = ?) AS liked,"
            + " EXISTS (SELECT 1 FROM posts r WHERE r.repost_of = p.post_id AND r.user_id = ?) AS reposted"
            + " FROM posts p WHERE p.post_id IN (%s)";

    /** The stored file of a post the reader may see. */
    public record Media(String type, String storedName) {
    }

    public int insert(Connection con, int userId, String kind, String title, String body,
            String mediaType, String mediaPath) throws SQLException {
        return insert(con, userId, kind, title, body, mediaType, mediaPath, 0);
    }

    /** The same in a group's discussion (groupId), or in the feed (0). */
    public int insert(Connection con, int userId, String kind, String title, String body,
            String mediaType, String mediaPath, int groupId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, kind);
            if (title == null) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, title);
            }
            ps.setString(4, body);
            if (mediaType == null) {
                ps.setNull(5, Types.VARCHAR);
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(5, mediaType);
                ps.setString(6, mediaPath);
            }
            if (groupId == 0) {
                ps.setNull(7, Types.INTEGER);
            } else {
                ps.setInt(7, groupId);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /** Reposts an original post. Returns false if the member had already reposted it. */
    public boolean insertRepost(Connection con, int userId, int originalId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT_REPOST)) {
            ps.setInt(1, userId);
            ps.setInt(2, originalId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Takes back the member's repost of an original post. Returns false if there was none. */
    public boolean deleteRepost(Connection con, int userId, int originalId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DELETE_REPOST)) {
            ps.setInt(1, userId);
            ps.setInt(2, originalId);
            return ps.executeUpdate() == 1;
        }
    }

    /**
     * Checks that the reader may read a post.
     *
     * @return the post itself for an original, the original for a repost, or 0 if the reader may not read it
     */
    /** The member's repost of this original, or 0. */
    public int findRepostId(Connection con, int userId, int originalId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT post_id FROM posts WHERE user_id = ? AND repost_of = ?")) {
            ps.setInt(1, userId);
            ps.setInt(2, originalId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public int readableTarget(Connection con, int postId, int readerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(CAN_READ)) {
            ps.setInt(1, postId);
            setReader(ps, 2, readerId);
            setReader(ps, 6, readerId);
            ps.setInt(10, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return 0;
                }
                int original = rs.getInt(1);
                return rs.wasNull() ? postId : original;
            }
        }
    }

    /** The author of a post, or 0. */
    public int findAuthor(Connection con, int postId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(AUTHOR)) {
            ps.setInt(1, postId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** One post the reader may read, with its original; null if they may not. */
    public Post findOne(Connection con, int postId, int readerId) throws SQLException {
        if (readableTarget(con, postId, readerId) == 0) {
            return null;
        }
        try (PreparedStatement ps = con.prepareStatement(ONE)) {
            ps.setInt(1, postId);
            List<Post> posts = list(con, ps, readerId);
            return posts.isEmpty() ? null : posts.get(0);
        }
    }

    /** Newest first. */
    public List<Post> findFeed(Connection con, int readerId, int limit, int offset) throws SQLException {
        return findFeed(con, readerId, limit, offset, false);
    }

    /** The reader's feed, newest first or, with relevantFirst, by the score of FEED_RELEVANT. */
    public List<Post> findFeed(Connection con, int readerId, int limit, int offset, boolean relevantFirst)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(relevantFirst ? FEED_RELEVANT : FEED)) {
            setReader(ps, 1, readerId);
            ps.setInt(5, limit);
            ps.setInt(6, offset);
            return list(con, ps, readerId);
        }
    }

    public List<Post> findOfConnections(Connection con, int readerId, int limit) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(OF_CONNECTIONS)) {
            ps.setInt(1, readerId);
            setReader(ps, 2, readerId);
            ps.setInt(6, limit);
            return list(con, ps, readerId);
        }
    }

    public int countFeed(Connection con, int readerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT)) {
            setReader(ps, 1, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Newest first: the posts of the author that the reader may see. */
    public List<Post> findByAuthor(Connection con, int readerId, int authorId, int limit, int offset)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(BY_AUTHOR)) {
            ps.setInt(1, authorId);
            setReader(ps, 2, readerId);
            ps.setInt(6, limit);
            ps.setInt(7, offset);
            return list(con, ps, readerId);
        }
    }

    public int countByAuthor(Connection con, int readerId, int authorId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT_BY_AUTHOR)) {
            ps.setInt(1, authorId);
            setReader(ps, 2, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** The photo or video of a post, or null if there is none or the reader may not see it. */
    public Media findMedia(Connection con, int postId, int readerId) throws SQLException {
        if (readableTarget(con, postId, readerId) == 0) {
            return null;
        }
        try (PreparedStatement ps = con.prepareStatement(MEDIA)) {
            ps.setInt(1, postId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new Media(rs.getString("media_type"), rs.getString("media_path")) : null;
            }
        }
    }

    /**
     * Deletes a post of the author, in the caller's transaction. Its likes,
     * comments and reposts go with it.
     *
     * @return the stored file name of its photo or video, "" without one, or null if the
     *         author has no such post
     */
    public String deleteOwn(Connection con, int postId, int authorId) throws SQLException {
        String media;
        try (PreparedStatement ps = con.prepareStatement(LOCK_OWN)) {
            ps.setInt(1, postId);
            ps.setInt(2, authorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                media = rs.getString(1);
            }
        }
        try (PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setInt(1, postId);
            ps.setInt(2, authorId);
            ps.executeUpdate();
        }
        return media == null ? "" : media;
    }

    /** Fills in the counts of each post's target (the original of a repost) and what the reader did. */
    public void fillStats(Connection con, int readerId, List<Post> posts) throws SQLException {
        Map<Integer, List<Post>> byTarget = new HashMap<>();
        for (Post post : posts) {
            byTarget.computeIfAbsent(post.getTarget().getPostId(), k -> new ArrayList<>()).add(post.getTarget());
        }
        if (byTarget.isEmpty()) {
            return;
        }
        String sql = String.format(STATS, String.join(",", Collections.nCopies(byTarget.size(), "?")));
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, readerId);
            ps.setInt(2, readerId);
            int i = 3;
            for (int id : byTarget.keySet()) {
                ps.setInt(i++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    for (Post target : byTarget.get(rs.getInt("post_id"))) {
                        target.setLikes(rs.getInt("likes"));
                        target.setComments(rs.getInt("comments"));
                        target.setReposts(rs.getInt("reposts"));
                        target.setLiked(rs.getBoolean("liked"));
                        target.setReposted(rs.getBoolean("reposted"));
                    }
                }
            }
        }
    }

    /** The four reader parameters of READABLE. */
    private static void setReader(PreparedStatement ps, int first, int readerId) throws SQLException {
        for (int i = 0; i < 4; i++) {
            ps.setInt(first + i, readerId);
        }
    }

    /** The reader may like and comment on the post: a feed post they read, or a post of a group they belong to. */
    public boolean mayReact(Connection con, int postId, int readerId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(MAY_REACT)) {
            ps.setInt(1, postId);
            ps.setInt(2, readerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** The posts of a group, newest first; the caller checked that the reader may read them. */
    public List<Post> findInGroup(Connection con, int readerId, int groupId, int limit, int offset)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(GROUP_POSTS)) {
            ps.setInt(1, groupId);
            ps.setInt(2, limit);
            ps.setInt(3, offset);
            return list(con, ps, readerId);
        }
    }

    public int countInGroup(Connection con, int groupId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COUNT_GROUP_POSTS)) {
            ps.setInt(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** The group of a post, or 0 for a post of the feed or a missing post. */
    public int findGroup(Connection con, int postId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT group_id FROM posts WHERE post_id = ?")) {
            ps.setInt(1, postId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /**
     * Deletes a post of a group (an owner or admin of the group removes it).
     *
     * @return its stored file, "" without one, or null if the group has no such post
     */
    public String deleteInGroup(Connection con, int postId, int groupId) throws SQLException {
        String media;
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT media_path FROM posts WHERE post_id = ? AND group_id = ? FOR UPDATE")) {
            ps.setInt(1, postId);
            ps.setInt(2, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                media = rs.getString(1);
            }
        }
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM posts WHERE post_id = ? AND group_id = ?")) {
            ps.setInt(1, postId);
            ps.setInt(2, groupId);
            ps.executeUpdate();
        }
        return media == null ? "" : media;
    }

    /** The stored files of a group's posts, to delete with the group. */
    public List<String> groupMedia(Connection con, int groupId) throws SQLException {
        List<String> files = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT media_path FROM posts WHERE group_id = ? AND media_path IS NOT NULL")) {
            ps.setInt(1, groupId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    files.add(rs.getString(1));
                }
            }
        }
        return files;
    }

    /** Reads the posts and, for reposts, their originals (which the reader sees through the repost). */
    private static List<Post> list(Connection con, PreparedStatement ps, int readerId) throws SQLException {
        List<Post> posts = new ArrayList<>();
        Map<Post, Integer> reposts = new IdentityHashMap<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Post p = map(rs, readerId);
                int original = rs.getInt("repost_of");
                if (!rs.wasNull()) {
                    reposts.put(p, original);
                }
                posts.add(p);
            }
        }
        if (reposts.isEmpty()) {
            return posts;
        }
        Set<Integer> ids = new LinkedHashSet<>(reposts.values());
        Map<Integer, Post> originals = new HashMap<>();
        String sql = POST_COLUMNS + " AND p.post_id IN (" + String.join(",", Collections.nCopies(ids.size(), "?")) + ")";
        try (PreparedStatement o = con.prepareStatement(sql)) {
            int i = 1;
            for (int id : ids) {
                o.setInt(i++, id);
            }
            try (ResultSet rs = o.executeQuery()) {
                while (rs.next()) {
                    Post original = map(rs, readerId);
                    originals.put(original.getPostId(), original);
                }
            }
        }
        // A repost whose original is gone in the meantime is left out.
        posts.removeIf(p -> reposts.containsKey(p) && !originals.containsKey(reposts.get(p)));
        for (Post p : posts) {
            Integer original = reposts.get(p);
            if (original != null) {
                // Each repost gets its own copy, so counts filled in for one never mix up two reposts.
                Post copy = copy(originals.get(original));
                p.setOriginal(copy);
            }
        }
        return posts;
    }

    private static Post copy(Post o) {
        Post p = new Post();
        p.setPostId(o.getPostId());
        p.setAuthor(o.getAuthor());
        p.setKind(o.getKind());
        p.setTitle(o.getTitle());
        p.setBody(o.getBody());
        p.setMediaType(o.getMediaType());
        p.setMinutesAgo(o.getMinutesAgo());
        p.setMine(o.isMine());
        p.setGroupId(o.getGroupId());
        return p;
    }

    private static Post map(ResultSet rs, int readerId) throws SQLException {
        Post p = new Post();
        p.setPostId(rs.getInt("post_id"));
        p.setAuthor(ConnectionDAO.mapMember(rs));
        p.setKind(rs.getString("kind"));
        p.setTitle(rs.getString("title"));
        p.setBody(rs.getString("body"));
        p.setMediaType(rs.getString("media_type"));
        p.setMinutesAgo(Math.max(0, rs.getLong("minutes_ago")));
        p.setMine(p.getAuthor().getUserId() == readerId);
        p.setGroupId(rs.getInt("group_id"));
        return p;
    }
}
