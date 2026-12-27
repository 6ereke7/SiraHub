package com.sirahub.service;

import com.sirahub.dao.NotificationDAO;
import com.sirahub.dao.PostDAO;
import com.sirahub.dao.PostReactionDAO;
import com.sirahub.dao.PostReactionDAO.CommentOwner;
import com.sirahub.dao.StatsDAO;
import com.sirahub.model.Post;
import com.sirahub.model.PostPage;
import com.sirahub.util.DBConnection;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Updates and articles that members share with their connections. A reader
 * sees their own posts and those of the members they are connected with;
 * only the author can delete a post.
 */
public class PostService {

    public static final int MAX_UPDATE = 3000;
    public static final int MAX_ARTICLE = 10000;
    public static final int MAX_TITLE = 150;
    private static final int MIN_TITLE = 3;
    public static final int PER_PAGE = 20;

    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cntrl}&&[^\n\t]]");
    private static final Pattern LINE_BREAKS = Pattern.compile("\\s*\\R\\s*");

    /** Which file comes with a post. */
    public enum MediaKind {
        PHOTO, VIDEO
    }

    /** Longest comment or reply, in characters. */
    public static final int MAX_COMMENT = 1250;
    /** First comments shown with a post in a list; the post's own page shows all. */
    private static final int COMMENTS_IN_LIST = 2;
    private static final int COMMENTS_ON_PAGE = 200;

    static final String LIKE_KEY = "notify.like";
    static final String COMMENT_KEY = "notify.comment";
    static final String REPLY_KEY = "notify.reply";
    static final String REPOST_KEY = "notify.repost";
    static final String MENTION_KEY = "notify.mention";
    /** At most this many members are notified of a mention in one post or comment. */
    private static final int MAX_MENTIONS = 20;

    /** What happened to a like, comment or repost. */
    public enum Outcome {
        DONE, NOT_FOUND
    }

    private final StatsDAO statsDAO = new StatsDAO();
    private final PostDAO postDAO = new PostDAO();
    private final com.sirahub.dao.MyPostDAO myPostDAO = new com.sirahub.dao.MyPostDAO();
    private final com.sirahub.dao.SettingsDAO settingsDAO = new com.sirahub.dao.SettingsDAO();
    private final PostReactionDAO reactionDAO = new PostReactionDAO();
    private final NotificationDAO notificationDAO = new NotificationDAO();
    private final com.sirahub.dao.MemberFollowDAO followDAO = new com.sirahub.dao.MemberFollowDAO();

    /**
     * Checks and saves a post. Text is kept as typed, apart from spaces at the
     * ends; pages escape it.
     *
     * @param media the photo or video, or null without one
     * @return the new post's id
     */
    public int create(int authorId, boolean article, String title, String body, MediaKind mediaKind,
            InputStream media) throws ValidationException, SQLException, IOException {
        return create(authorId, null, article, title, body, mediaKind, media, 0);
    }

    /**
     * The same, naming the author for mentions (authorName), in a group's
     * discussion (groupId) or in the feed (0). Members named as "@Full Name"
     * who can read the post are notified.
     */
    public int create(int authorId, String authorName, boolean article, String title, String body,
            MediaKind mediaKind, InputStream media, int groupId) throws ValidationException, SQLException, IOException {
        String[] checked = check(article, title, body, media != null);
        String heading = checked[0];
        String text = checked[1];

        String stored = null;
        if (media != null) {
            stored = mediaKind == MediaKind.VIDEO ? PostMediaStorage.storeVideo(media) : PostMediaStorage.storePhoto(media);
        }
        try (Connection con = DBConnection.getConnection()) {
            int id = postDAO.insert(con, authorId, article ? "Article" : "Update", article ? heading : null, text,
                    stored == null ? null : (mediaKind == MediaKind.VIDEO ? "Video" : "Photo"), stored, groupId);
            if (authorName != null) {
                mentions(con, authorId, authorName, (article ? heading + "\n" : "") + text, id, page(id));
            }
            return id;
        } catch (SQLException | RuntimeException e) {
            // Nothing refers to the file, so it must not stay behind.
            if (stored != null) {
                PostMediaStorage.delete(stored);
            }
            throw e;
        }
    }

    /**
     * Checks the title and text of a post as typed, and returns them tidied:
     * {title, text}. The same rules apply when a post is created and edited.
     */
    private static String[] check(boolean article, String title, String body, boolean hasMedia)
            throws ValidationException {
        String text = body == null ? "" : body.strip().replace("\r\n", "\n").replace('\r', '\n');
        String heading = title == null ? "" : LINE_BREAKS.matcher(title.strip()).replaceAll(" ");
        Map<String, String> errors = new LinkedHashMap<>();
        if (article) {
            int length = heading.codePointCount(0, heading.length());
            if (length < MIN_TITLE) {
                errors.put("title", "error.post.title.empty");
            } else if (length > MAX_TITLE) {
                errors.put("title", "error.post.title.long");
            } else if (CONTROL_CHARS.matcher(heading).find()) {
                errors.put("title", "error.post.characters");
            }
        }
        int length = text.codePointCount(0, text.length());
        if (text.isEmpty() && (article || !hasMedia)) {
            errors.put("body", article ? "error.post.article.empty" : "error.post.empty");
        } else if (length > (article ? MAX_ARTICLE : MAX_UPDATE)) {
            errors.put("body", article ? "error.post.article.long" : "error.post.long");
        } else if (CONTROL_CHARS.matcher(text).find()) {
            errors.put("body", "error.post.characters");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        return new String[] {heading, text};

    }

    /** One page of the member's own collection (My Posts), newest first, with the counts of each tab. */
    public MyPostPage collection(int userId, com.sirahub.dao.MyPostDAO.Tab tab, int requestedPage) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int[] counts = myPostDAO.count(con, userId);
            int total = counts[tab.ordinal()];
            int pageCount = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
            int page = Math.min(Math.max(1, requestedPage), pageCount);
            return new MyPostPage(myPostDAO.find(con, userId, tab, PER_PAGE, (page - 1) * PER_PAGE),
                    counts, page, pageCount);
        }
    }

    /** One of the member's own posts (not a repost), for the edit form; null if it is not theirs. */
    public com.sirahub.dao.MyPostDAO.MyPost findOwn(int userId, int postId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return myPostDAO.findOwnOriginal(con, userId, postId);
        }
    }

    /**
     * Changes the title and text of the member's own post, with the rules of a
     * new post. Its photo or video, likes, comments and reposts stay. Returns
     * false if the post is not theirs or is a repost.
     */
    public boolean edit(int userId, int postId, String title, String body) throws ValidationException, SQLException {
        try (Connection con = DBConnection.getConnection()) {
            com.sirahub.dao.MyPostDAO.MyPost own = myPostDAO.findOwnOriginal(con, userId, postId);
            if (own == null) {
                return false;
            }
            boolean article = "Article".equals(own.getKind());
            String[] checked = check(article, title, body, own.getMediaType() != null);
            return myPostDAO.updateText(con, userId, postId, article ? checked[0] : null, checked[1]);
        }
    }

    /** A page of My Posts and how many rows each tab has. */
    public record MyPostPage(java.util.List<com.sirahub.dao.MyPostDAO.MyPost> posts, int[] counts, int page,
            int pageCount) {
        public java.util.List<com.sirahub.dao.MyPostDAO.MyPost> getPosts() { return posts; }
        public int getAll() { return counts[0]; }
        public int getOwn() { return counts[1]; }
        public int getReposted() { return counts[2]; }
        public int getPage() { return page; }
        public int getPageCount() { return pageCount; }
    }

    /**
     * One page of the posts the reader can see, newest first or most relevant
     * first (Settings > Feed). A page after the last shows the last.
     */
    public PostPage feed(int readerId, int requestedPage) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = postDAO.countFeed(con, readerId);
            int pages = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
            int page = Math.min(Math.max(1, requestedPage), pages);
            List<Post> posts = postDAO.findFeed(con, readerId, PER_PAGE, (page - 1) * PER_PAGE,
                    settingsDAO.find(con, readerId).isRelevantFirst());
            seen(con, readerId, posts);
            details(con, readerId, posts, COMMENTS_IN_LIST);
            return new PostPage(posts, page, pages, total);
        }
    }

    /** The first posts of the reader's feed, their own included, in the order chosen in Settings. */
    public List<Post> latest(int readerId, int limit) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            List<Post> posts = postDAO.findFeed(con, readerId, limit, 0, settingsDAO.find(con, readerId).isRelevantFirst());
            seen(con, readerId, posts);
            details(con, readerId, posts, COMMENTS_IN_LIST);
            return posts;
        }
    }

    /** One page of the posts of one author that the reader can see, newest first. */
    public PostPage ofAuthor(int readerId, int authorId, int requestedPage) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = postDAO.countByAuthor(con, readerId, authorId);
            int pages = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
            int page = Math.min(Math.max(1, requestedPage), pages);
            List<Post> posts = postDAO.findByAuthor(con, readerId, authorId, PER_PAGE, (page - 1) * PER_PAGE);
            seen(con, readerId, posts);
            details(con, readerId, posts, COMMENTS_IN_LIST);
            return new PostPage(posts, page, pages, total);
        }
    }

    /** The newest posts of one author that the reader can see, and how many there are. */
    public PostPage latestOfAuthor(int readerId, int authorId, int limit) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = postDAO.countByAuthor(con, readerId, authorId);
            List<Post> posts = postDAO.findByAuthor(con, readerId, authorId, limit, 0);
            seen(con, readerId, posts);
            details(con, readerId, posts, COMMENTS_IN_LIST);
            return new PostPage(posts, 1, 1, total);
        }
    }

    /** Counts an impression for every post of someone else that the reader was shown. */
    private void seen(Connection con, int readerId, List<Post> posts) throws SQLException {
        List<Integer> others = new ArrayList<>();
        for (Post post : posts) {
            // A repost counts for the original, which is what the reader read.
            Post target = post.getTarget();
            if (!target.isMine() && !others.contains(target.getPostId())) {
                others.add(target.getPostId());
            }
        }
        statsDAO.recordImpressions(con, readerId, others);
    }

    /** Counts, what the reader did, the first comments of each post, and whether the reader follows the authors. */
    private void details(Connection con, int readerId, List<Post> posts, int comments) throws SQLException {
        postDAO.fillStats(con, readerId, posts);
        reactionDAO.fillComments(con, readerId, posts, comments);
        java.util.Set<Integer> authors = new java.util.HashSet<>();
        for (Post post : posts) {
            authors.add(post.getAuthor().getUserId());
            authors.add(post.getTarget().getAuthor().getUserId());
        }
        authors.remove(readerId);
        Map<Integer, com.sirahub.dao.MemberFollowDAO.State> states = followDAO.states(con, readerId, authors);
        for (Post post : posts) {
            for (com.sirahub.model.NetworkMember author : List.of(post.getAuthor(), post.getTarget().getAuthor())) {
                com.sirahub.dao.MemberFollowDAO.State state = states.get(author.getUserId());
                if (state != null) {
                    author.setFollowed(state.followed());
                    author.setOpenToFollow(state.openToFollow());
                    if (state.connected()) {
                        author.setState(com.sirahub.model.NetworkMember.State.CONNECTED);
                    }
                }
            }
        }
    }

    /** The posts of a group, newest first, with their details. The caller checked that the reader may read them. */
    public PostPage ofGroup(int readerId, int groupId, int requestedPage) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int total = postDAO.countInGroup(con, groupId);
            int pages = Math.max(1, (total + PER_PAGE - 1) / PER_PAGE);
            int page = Math.min(Math.max(1, requestedPage), pages);
            List<Post> posts = postDAO.findInGroup(con, readerId, groupId, PER_PAGE, (page - 1) * PER_PAGE);
            details(con, readerId, posts, COMMENTS_IN_LIST);
            return new PostPage(posts, page, pages, total);
        }
    }

    /**
     * Notifies the members named as "@Full Name" in a text, if they can read
     * the post. Only members the author knows are looked at: connections,
     * followers, members the author follows, and members of the author's groups.
     */
    private void mentions(Connection con, int authorId, String authorName, String text, int postId, String page)
            throws SQLException {
        if (text == null || text.indexOf('@') < 0) {
            return;
        }
        String lower = text.toLowerCase(java.util.Locale.ROOT);
        int told = 0;
        for (com.sirahub.model.NetworkMember m : followDAO.findMentionable(con, authorId)) {
            String name = m.getFullName() == null ? "" : m.getFullName().strip();
            if (name.isEmpty() || !lower.contains("@" + name.toLowerCase(java.util.Locale.ROOT))) {
                continue;
            }
            if (postDAO.readableTarget(con, postId, m.getUserId()) == 0) {
                continue;
            }
            if (!notificationDAO.hasFrom(con, m.getUserId(), authorId, MENTION_KEY, page)) {
                notificationDAO.insertMemberNews(con, m.getUserId(), authorId, MENTION_KEY, authorName, page);
            }
            if (++told >= MAX_MENTIONS) {
                return;
            }
        }
    }

    /**
     * One post with all its comments, or null if the reader may not read it.
     * Reading it counts as an impression.
     */
    public Post view(int readerId, int postId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            Post post = postDAO.findOne(con, postId, readerId);
            if (post == null) {
                return null;
            }
            List<Post> one = List.of(post);
            seen(con, readerId, one);
            details(con, readerId, one, COMMENTS_ON_PAGE);
            return post;
        }
    }

    /** One post as a list shows it (for a page that updates one post), or null. */
    public Post card(int readerId, int postId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            Post post = postDAO.findOne(con, postId, readerId);
            if (post != null) {
                details(con, readerId, List.of(post), COMMENTS_IN_LIST);
            }
            return post;
        }
    }

    /** The reader's own repost of this post (or of its original), as a card; null if there is none. */
    public Post repostOf(int readerId, int postId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            int target = postDAO.readableTarget(con, postId, readerId);
            int repostId = target == 0 ? 0 : postDAO.findRepostId(con, readerId, target);
            if (repostId == 0) {
                return null;
            }
            Post post = postDAO.findOne(con, repostId, readerId);
            if (post != null) {
                details(con, readerId, List.of(post), COMMENTS_IN_LIST);
            }
            return post;
        }
    }

    /** The post to share in a message: the original the reader may read, or 0. */
    public int shareable(int readerId, int postId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return postId <= 0 ? 0 : postDAO.readableTarget(con, postId, readerId);
        }
    }

    /** The address of a post's own page. */
    public static String page(int postId) {
        return "/posts/view?id=" + postId;
    }

    /**
     * Likes a post, or takes the like back. A repost passes the like on to
     * its original. The author hears about a like once from each member.
     */
    public Outcome like(int readerId, String readerName, int postId, boolean like) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int target = postDAO.readableTarget(con, postId, readerId);
                if (target == 0 || !postDAO.mayReact(con, target, readerId)) {
                    con.rollback();
                    return Outcome.NOT_FOUND;
                }
                if (!like) {
                    reactionDAO.unlike(con, target, readerId);
                } else if (reactionDAO.like(con, target, readerId)) {
                    tell(con, postDAO.findAuthor(con, target), readerId, readerName, LIKE_KEY, page(target), true);
                }
                con.commit();
                return Outcome.DONE;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * Reposts a post to the reader's connections, or takes the repost back.
     * A member may repost their own post too, once, like any other.
     */
    public Outcome repost(int readerId, String readerName, int postId, boolean repost) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int target = postDAO.readableTarget(con, postId, readerId);
                // Posts of a group stay in the group: they cannot be reposted.
                if (target == 0 || postDAO.findGroup(con, target) != 0) {
                    con.rollback();
                    return Outcome.NOT_FOUND;
                }
                int author = postDAO.findAuthor(con, target);
                if (!repost) {
                    postDAO.deleteRepost(con, readerId, target);
                } else if (postDAO.insertRepost(con, readerId, target)) {
                    tell(con, author, readerId, readerName, REPOST_KEY, page(target), true);
                }
                con.commit();
                return Outcome.DONE;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * Comments on a post, or replies to a comment of it (parentId). A reply to
     * a reply belongs to the same first comment. Tells the post's author and,
     * for a reply, the author of the comment.
     *
     * @return the new comment's id, or 0 if the reader may not read the post or the comment is not on it
     */
    public int comment(int readerId, String readerName, int postId, int parentId, String body)
            throws ValidationException, SQLException {
        String text = body == null ? "" : body.strip().replace("\r\n", "\n").replace('\r', '\n');
        if (text.isEmpty()) {
            throw new ValidationException(Map.of("comment", "error.comment.empty"));
        }
        if (text.codePointCount(0, text.length()) > MAX_COMMENT) {
            throw new ValidationException(Map.of("comment", "error.comment.long"));
        }
        if (CONTROL_CHARS.matcher(text).find()) {
            throw new ValidationException(Map.of("comment", "error.post.characters"));
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                int target = postDAO.readableTarget(con, postId, readerId);
                if (target == 0 || !postDAO.mayReact(con, target, readerId)) {
                    con.rollback();
                    return 0;
                }
                int first = 0;
                int repliedTo = 0;
                if (parentId != 0) {
                    CommentOwner parent = reactionDAO.findComment(con, parentId);
                    if (parent == null || parent.postId() != target) {
                        con.rollback();
                        return 0;
                    }
                    first = parent.parentId() == 0 ? parent.commentId() : parent.parentId();
                    repliedTo = parent.authorId();
                }
                int id = reactionDAO.insertComment(con, target, readerId, first, text);
                String page = page(target) + "#comment-" + id;
                int author = postDAO.findAuthor(con, target);
                if (repliedTo != 0 && repliedTo != readerId) {
                    tell(con, repliedTo, readerId, readerName, REPLY_KEY, page, false);
                }
                if (author != repliedTo) {
                    tell(con, author, readerId, readerName, COMMENT_KEY, page, false);
                }
                mentions(con, readerId, readerName, text, target, page);
                con.commit();
                return id;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * Deletes a comment (with its replies). Its author may, and so may the
     * author of the post.
     *
     * @return the post it was on, or 0 if the reader may not delete it
     */
    public int deleteComment(int readerId, int commentId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            CommentOwner comment = reactionDAO.findComment(con, commentId);
            if (comment == null || (comment.authorId() != readerId && comment.postAuthorId() != readerId)
                    || postDAO.readableTarget(con, comment.postId(), readerId) == 0) {
                return 0;
            }
            reactionDAO.deleteComment(con, commentId);
            return comment.postId();
        }
    }

    /** Notifies the author of a post about a member's action, but never about their own. */
    private void tell(Connection con, int userId, int actorId, String actorName, String key, String page,
            boolean once) throws SQLException {
        if (userId == 0 || userId == actorId) {
            return;
        }
        if (once && notificationDAO.hasFrom(con, userId, actorId, key, page)) {
            return;
        }
        notificationDAO.insertMemberNews(con, userId, actorId, key, actorName, page);
    }

    /** A post's stored file and its content type, or null if the reader may not see it. */
    public StoredMedia media(int postId, int readerId) throws SQLException {
        PostDAO.Media media;
        try (Connection con = DBConnection.getConnection()) {
            media = postDAO.findMedia(con, postId, readerId);
        }
        if (media == null) {
            return null;
        }
        Path file = PostMediaStorage.find(media.storedName());
        return file == null ? null : new StoredMedia(file, PostMediaStorage.contentType(media.storedName()));
    }

    /** Deletes a post of the author. Returns false if the author has no such post. */
    public boolean delete(int postId, int authorId) throws SQLException {
        String stored;
        try (Connection con = DBConnection.getConnection()) {
            stored = postDAO.deleteOwn(con, postId, authorId);
        }
        if (stored == null) {
            return false;
        }
        if (!stored.isEmpty()) {
            PostMediaStorage.delete(stored);
        }
        return true;
    }

    /** A file to send, with its content type. */
    public record StoredMedia(Path file, String contentType) {
    }
}
