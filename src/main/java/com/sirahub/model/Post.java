package com.sirahub.model;

import java.util.ArrayList;
import java.util.List;

/**
 * An update or article shared by a member with their connections. The author
 * carries only public parts (name, role, headline, company, whether there is a
 * photo), never an email address or phone number.
 */
public class Post {

    private int postId;
    private NetworkMember author;
    private String kind;
    private String title;
    private String body;
    private String mediaType;
    private long minutesAgo;
    private boolean mine;
    /** For a repost: the original post, shown inside it. Likes, comments and reposts belong to the original. */
    private Post original;
    private int likes;
    private int comments;
    private int reposts;
    private boolean liked;
    private boolean reposted;
    /** The first comments shown with the post, each with its replies. */
    private List<PostComment> commentList = new ArrayList<>();

    public int getPostId() {
        return postId;
    }

    public void setPostId(int postId) {
        this.postId = postId;
    }

    public NetworkMember getAuthor() {
        return author;
    }

    public void setAuthor(NetworkMember author) {
        this.author = author;
    }

    /** "Update" or "Article". */
    public String getKind() {
        return kind;
    }

    public void setKind(String kind) {
        this.kind = kind;
    }

    public boolean isArticle() {
        return "Article".equals(kind);
    }

    /** The title of an article; null for an update. */
    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    /** "Photo", "Video" or null. */
    public String getMediaType() {
        return mediaType;
    }

    public void setMediaType(String mediaType) {
        this.mediaType = mediaType;
    }

    public boolean isPhoto() {
        return "Photo".equals(mediaType);
    }

    public boolean isVideo() {
        return "Video".equals(mediaType);
    }

    public long getMinutesAgo() {
        return minutesAgo;
    }

    public void setMinutesAgo(long minutesAgo) {
        this.minutesAgo = minutesAgo;
    }

    /** Whether the reader wrote it, and so may delete it. */
    public boolean isMine() {
        return mine;
    }

    public void setMine(boolean mine) {
        this.mine = mine;
    }

    public Post getOriginal() {
        return original;
    }

    public void setOriginal(Post original) {
        this.original = original;
    }

    public boolean isRepost() {
        return original != null;
    }

    /** The post that is liked, commented on and reposted: the original of a repost, otherwise this one. */
    public Post getTarget() {
        return original != null ? original : this;
    }

    public int getLikes() {
        return likes;
    }

    public void setLikes(int likes) {
        this.likes = likes;
    }

    public int getComments() {
        return comments;
    }

    public void setComments(int comments) {
        this.comments = comments;
    }

    public int getReposts() {
        return reposts;
    }

    public void setReposts(int reposts) {
        this.reposts = reposts;
    }

    /** The reader likes this post. */
    public boolean isLiked() {
        return liked;
    }

    public void setLiked(boolean liked) {
        this.liked = liked;
    }

    /** The reader reposted this post. */
    public boolean isReposted() {
        return reposted;
    }

    public void setReposted(boolean reposted) {
        this.reposted = reposted;
    }

    public List<PostComment> getCommentList() {
        return commentList;
    }

    public void setCommentList(List<PostComment> commentList) {
        this.commentList = commentList;
    }

    /** How many first comments and replies are shown. */
    public int getCommentsShown() {
        int n = 0;
        for (PostComment c : commentList) {
            n += 1 + c.getReplies().size();
        }
        return n;
    }

    private int groupId;

    /** The group whose discussion the post is in, or 0 for a post of the feed. */
    public int getGroupId() {
        return groupId;
    }

    public void setGroupId(int groupId) {
        this.groupId = groupId;
    }

    public boolean isInGroup() {
        return groupId != 0;
    }
}
