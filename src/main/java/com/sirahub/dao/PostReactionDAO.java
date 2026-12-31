package com.sirahub.dao;

import com.sirahub.model.Post;
import com.sirahub.model.PostComment;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Likes and comments of posts. The callers check first that the member may
 * read the post (PostDAO.readableTarget); these queries only store and read.
 * Comments of members who are no longer active are left out, like their posts.
 */
public class PostReactionDAO {

    private static final String LIKE = "INSERT IGNORE INTO post_likes (post_id, user_id) VALUES (?, ?)";

    private static final String UNLIKE = "DELETE FROM post_likes WHERE post_id = ? AND user_id = ?";

    private static final String INSERT_COMMENT =
            "INSERT INTO post_comments (post_id, user_id, parent_id, body) VALUES (?, ?, ?, ?)";

    /** A comment with the author of its post. */
    private static final String FIND_COMMENT =
            "SELECT pc.comment_id, pc.post_id, pc.user_id, pc.parent_id, p.user_id AS post_author"
            + " FROM post_comments pc JOIN posts p ON p.post_id = pc.post_id WHERE pc.comment_id = ?";

    private static final String DELETE_COMMENT = "DELETE FROM post_comments WHERE comment_id = ?";

    private static final String COMMENT_COLUMNS =
            ConnectionDAO.MEMBER_COLUMNS + ", pc.comment_id, pc.post_id, pc.parent_id, pc.body,"
            + " TIMESTAMPDIFF(MINUTE, pc.created_at, NOW()) AS minutes_ago"
            + ConnectionDAO.MEMBER_JOINS + " JOIN post_comments pc ON pc.user_id = u.user_id"
            + " WHERE" + ConnectionDAO.IN_NETWORK;

    /** The newest first comments of each post (at most ? of each), oldest first. */
    private static final String FIRST_COMMENTS =
            "SELECT * FROM (" + COMMENT_COLUMNS.replace("SELECT ", "SELECT ROW_NUMBER() OVER"
            + " (PARTITION BY pc.post_id ORDER BY pc.comment_id DESC) AS n, ")
            + " AND pc.parent_id IS NULL AND pc.post_id IN (%s)) t WHERE t.n <= ? ORDER BY t.comment_id";

    private static final String REPLIES =
            COMMENT_COLUMNS + " AND pc.parent_id IN (%s) ORDER BY pc.comment_id";

    /** Likes a post. Returns false if the member already liked it. */
    public boolean like(Connection con, int postId, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(LIKE)) {
            ps.setInt(1, postId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Takes a like back. Returns false if there was none. */
    public boolean unlike(Connection con, int postId, int userId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(UNLIKE)) {
            ps.setInt(1, postId);
            ps.setInt(2, userId);
            return ps.executeUpdate() == 1;
        }
    }

    /** Stores a comment, or a reply when parentId is not 0, and returns its id. */
    public int insertComment(Connection con, int postId, int userId, int parentId, String body) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(INSERT_COMMENT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, postId);
            ps.setInt(2, userId);
            if (parentId == 0) {
                ps.setNull(3, java.sql.Types.INTEGER);
            } else {
                ps.setInt(3, parentId);
            }
            ps.setString(4, body);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /** Who wrote a comment, where it belongs, and who wrote the post. */
    public record CommentOwner(int commentId, int postId, int authorId, int parentId, int postAuthorId) {
    }

    /** The comment, or null if there is none. */
    public CommentOwner findComment(Connection con, int commentId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FIND_COMMENT)) {
            ps.setInt(1, commentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new CommentOwner(rs.getInt("comment_id"), rs.getInt("post_id"), rs.getInt("user_id"),
                        rs.getInt("parent_id"), rs.getInt("post_author"));
            }
        }
    }

    /** Deletes a comment and its replies. */
    public void deleteComment(Connection con, int commentId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(DELETE_COMMENT)) {
            ps.setInt(1, commentId);
            ps.executeUpdate();
        }
    }

    /**
     * Fills in the comments of each post's target: the newest first comments
     * (at most perPost of each, shown oldest first) with all their replies.
     */
    public void fillComments(Connection con, int readerId, List<Post> posts, int perPost) throws SQLException {
        Map<Integer, List<Post>> byTarget = new HashMap<>();
        for (Post post : posts) {
            byTarget.computeIfAbsent(post.getTarget().getPostId(), k -> new ArrayList<>()).add(post.getTarget());
        }
        if (byTarget.isEmpty()) {
            return;
        }
        Map<Integer, Integer> postAuthor = new HashMap<>();
        for (List<Post> same : byTarget.values()) {
            postAuthor.put(same.get(0).getPostId(), same.get(0).getAuthor().getUserId());
        }
        Map<Integer, List<PostComment>> firsts = new HashMap<>();
        Map<Integer, PostComment> byId = new HashMap<>();
        String sql = String.format(FIRST_COMMENTS, marks(byTarget.size()));
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            int i = 1;
            for (int id : byTarget.keySet()) {
                ps.setInt(i++, id);
            }
            ps.setInt(i, perPost);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PostComment c = map(rs, readerId, postAuthor);
                    firsts.computeIfAbsent(c.getPostId(), k -> new ArrayList<>()).add(c);
                    byId.put(c.getCommentId(), c);
                }
            }
        }
        if (!byId.isEmpty()) {
            try (PreparedStatement ps = con.prepareStatement(String.format(REPLIES, marks(byId.size())))) {
                int i = 1;
                for (int id : byId.keySet()) {
                    ps.setInt(i++, id);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        PostComment reply = map(rs, readerId, postAuthor);
                        byId.get(reply.getParentId()).getReplies().add(reply);
                    }
                }
            }
        }
        for (Map.Entry<Integer, List<Post>> entry : byTarget.entrySet()) {
            List<PostComment> list = firsts.getOrDefault(entry.getKey(), List.of());
            for (Post target : entry.getValue()) {
                target.setCommentList(list);
            }
        }
    }

    private static String marks(int n) {
        return String.join(",", Collections.nCopies(n, "?"));
    }

    private static PostComment map(ResultSet rs, int readerId, Map<Integer, Integer> postAuthor) throws SQLException {
        PostComment c = new PostComment();
        c.setCommentId(rs.getInt("comment_id"));
        c.setPostId(rs.getInt("post_id"));
        c.setParentId(rs.getInt("parent_id"));
        c.setAuthor(ConnectionDAO.mapMember(rs));
        c.setBody(rs.getString("body"));
        c.setMinutesAgo(Math.max(0, rs.getLong("minutes_ago")));
        c.setMine(c.getAuthor().getUserId() == readerId);
        c.setCanDelete(c.isMine() || postAuthor.getOrDefault(c.getPostId(), 0) == readerId);
        return c;
    }
}
