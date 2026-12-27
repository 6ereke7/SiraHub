package com.sirahub.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A comment on a post, or a reply to one. Replies are one level deep: a reply
 * to a reply belongs to the same first comment. The author carries only public
 * parts, like the author of a post.
 */
public class PostComment {

    private int commentId;
    private int postId;
    private int parentId;
    private NetworkMember author;
    private String body;
    private long minutesAgo;
    private boolean mine;
    private boolean canDelete;
    private List<PostComment> replies = new ArrayList<>();

    public int getCommentId() {
        return commentId;
    }

    public void setCommentId(int commentId) {
        this.commentId = commentId;
    }

    public int getPostId() {
        return postId;
    }

    public void setPostId(int postId) {
        this.postId = postId;
    }

    /** The first comment this one replies to, or 0 for a first comment. */
    public int getParentId() {
        return parentId;
    }

    public void setParentId(int parentId) {
        this.parentId = parentId;
    }

    public NetworkMember getAuthor() {
        return author;
    }

    public void setAuthor(NetworkMember author) {
        this.author = author;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public long getMinutesAgo() {
        return minutesAgo;
    }

    public void setMinutesAgo(long minutesAgo) {
        this.minutesAgo = minutesAgo;
    }

    /** The reader wrote it. */
    public boolean isMine() {
        return mine;
    }

    public void setMine(boolean mine) {
        this.mine = mine;
    }

    /** The reader may delete it: they wrote it, or they wrote the post. */
    public boolean isCanDelete() {
        return canDelete;
    }

    public void setCanDelete(boolean canDelete) {
        this.canDelete = canDelete;
    }

    public List<PostComment> getReplies() {
        return replies;
    }

    public void setReplies(List<PostComment> replies) {
        this.replies = replies;
    }
}
