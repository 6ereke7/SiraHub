package com.sirahub.dao;

import com.sirahub.model.NetworkMember;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * A member's own collection (My Posts): the posts they published and the posts
 * they reposted, newest first. Only the member's own rows are read, so nobody
 * sees or manages another member's collection. A repost keeps showing its
 * original with the original author; when that author's account is no longer
 * active the original is hidden, but the member can still remove the repost.
 */
public class MyPostDAO {

    /** All, only the member's own posts, or only their reposts. */
    public enum Tab { ALL, POSTS, REPOSTS }

    /** The post whose counts are shown: the original of a repost, or the post itself. */
    private static final String TARGET = "IFNULL(p.repost_of, p.post_id)";

    private static final String COLUMNS =
            "SELECT p.post_id, p.repost_of, p.kind, p.title, p.body, p.media_type, p.group_id, g.name AS group_name,"
            + " TIMESTAMPDIFF(MINUTE, p.created_at, NOW()) AS minutes_ago, p.edited_at IS NOT NULL AS edited,"
            + " o.kind AS o_kind, o.title AS o_title, o.body AS o_body, o.media_type AS o_media,"
            + " TIMESTAMPDIFF(MINUTE, o.created_at, NOW()) AS o_minutes,"
            + " u.user_id, u.full_name, u.role, sp.headline, co.company_name, sp.photo_path IS NOT NULL AS has_photo,"
            + " (u.user_id IS NOT NULL AND" + PostDAO.active("u") + ") AS o_active,"
            + " (SELECT COUNT(*) FROM post_likes l JOIN users lu ON lu.user_id = l.user_id"
            + "   WHERE l.post_id = " + TARGET + " AND" + PostDAO.active("lu") + ") AS likes,"
            + " (SELECT COUNT(*) FROM post_comments pc JOIN users cu ON cu.user_id = pc.user_id"
            + "   WHERE pc.post_id = " + TARGET + " AND" + PostDAO.active("cu") + ") AS comments,"
            + " (SELECT COUNT(*) FROM posts r JOIN users ru ON ru.user_id = r.user_id"
            + "   WHERE r.repost_of = " + TARGET + " AND" + PostDAO.active("ru") + ") AS reposts";

    private static final String FROM =
            " FROM posts p"
            + " LEFT JOIN posts o ON o.post_id = p.repost_of"
            + " LEFT JOIN users u ON u.user_id = o.user_id"
            + " LEFT JOIN seeker_profiles sp ON sp.user_id = u.user_id"
            + " LEFT JOIN companies co ON co.company_id = u.company_id"
            + " LEFT JOIN member_groups g ON g.group_id = p.group_id"
            + " WHERE p.user_id = ?";

    public List<MyPost> find(Connection con, int userId, Tab tab, int limit, int offset) throws SQLException {
        List<MyPost> posts = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(COLUMNS + FROM + filter(tab)
                + " ORDER BY p.created_at DESC, p.post_id DESC LIMIT ? OFFSET ?")) {
            ps.setInt(1, userId);
            ps.setInt(2, limit);
            ps.setInt(3, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    posts.add(map(rs));
                }
            }
        }
        return posts;
    }

    /** How many rows each tab has: all, own posts, reposts. */
    public int[] count(Connection con, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COUNT(*), COALESCE(SUM(repost_of IS NULL), 0), COALESCE(SUM(repost_of IS NOT NULL), 0)"
                + " FROM posts WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new int[] {rs.getInt(1), rs.getInt(2), rs.getInt(3)};
            }
        }
    }

    /** One of the member's own posts (not a repost) for the edit form, or null. */
    public MyPost findOwnOriginal(Connection con, int userId, int postId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(COLUMNS + FROM + " AND p.post_id = ? AND p.repost_of IS NULL")) {
            ps.setInt(1, userId);
            ps.setInt(2, postId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Changes the text of the member's own post. Returns false if it is not theirs or is a repost. */
    public boolean updateText(Connection con, int userId, int postId, String title, String body) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE posts SET title = ?, body = ?, edited_at = NOW()"
                + " WHERE post_id = ? AND user_id = ? AND repost_of IS NULL")) {
            ps.setString(1, title);
            ps.setString(2, body);
            ps.setInt(3, postId);
            ps.setInt(4, userId);
            return ps.executeUpdate() == 1;
        }
    }

    private static String filter(Tab tab) {
        return switch (tab) {
            case POSTS -> " AND p.repost_of IS NULL";
            case REPOSTS -> " AND p.repost_of IS NOT NULL";
            case ALL -> "";
        };
    }

    private static MyPost map(ResultSet rs) throws SQLException {
        MyPost m = new MyPost();
        m.postId = rs.getInt("post_id");
        int original = rs.getInt("repost_of");
        m.repost = !rs.wasNull();
        m.kind = rs.getString("kind");
        m.title = rs.getString("title");
        m.body = rs.getString("body");
        m.mediaType = rs.getString("media_type");
        m.groupId = rs.getInt("group_id");
        m.groupName = rs.getString("group_name");
        m.minutesAgo = Math.max(0, rs.getLong("minutes_ago"));
        m.edited = rs.getBoolean("edited");
        m.likes = rs.getInt("likes");
        m.comments = rs.getInt("comments");
        m.reposts = rs.getInt("reposts");
        if (m.repost) {
            m.originalId = original;
            m.originalAvailable = rs.getBoolean("o_active");
            m.originalKind = rs.getString("o_kind");
            m.originalTitle = rs.getString("o_title");
            m.originalBody = rs.getString("o_body");
            m.originalMediaType = rs.getString("o_media");
            m.originalMinutesAgo = Math.max(0, rs.getLong("o_minutes"));
            if (rs.getObject("user_id") != null) {
                m.originalAuthor = ConnectionDAO.mapMember(rs);
            }
        }
        return m;
    }

    /** One row of My Posts: a post of the member, or their repost with its original. */
    public static class MyPost {
        private int postId;
        private boolean repost;
        private String kind;
        private String title;
        private String body;
        private String mediaType;
        private int groupId;
        private String groupName;
        private long minutesAgo;
        private boolean edited;
        private int likes;
        private int comments;
        private int reposts;
        private int originalId;
        private boolean originalAvailable;
        private String originalKind;
        private String originalTitle;
        private String originalBody;
        private String originalMediaType;
        private long originalMinutesAgo;
        private NetworkMember originalAuthor;

        public int getPostId() { return postId; }
        public boolean isRepost() { return repost; }
        public String getKind() { return kind; }
        public String getTitle() { return title; }
        public String getBody() { return body; }
        public String getMediaType() { return mediaType; }
        public int getGroupId() { return groupId; }
        public String getGroupName() { return groupName; }
        public boolean isInGroup() { return groupId > 0; }
        /** For a repost: when the member reposted it. */
        public long getMinutesAgo() { return minutesAgo; }
        public boolean isEdited() { return edited; }
        /** Counts of the post itself, or of the original of a repost. */
        public int getLikes() { return likes; }
        public int getComments() { return comments; }
        public int getReposts() { return reposts; }
        public int getOriginalId() { return originalId; }
        /** The page that opens: the original of a repost, or the post itself. */
        public int getOpenId() { return repost ? originalId : postId; }
        public boolean isOriginalAvailable() { return originalAvailable; }
        public String getOriginalKind() { return originalKind; }
        public String getOriginalTitle() { return originalTitle; }
        public String getOriginalBody() { return originalBody; }
        public String getOriginalMediaType() { return originalMediaType; }
        public long getOriginalMinutesAgo() { return originalMinutesAgo; }
        public NetworkMember getOriginalAuthor() { return originalAuthor; }
    }
}
