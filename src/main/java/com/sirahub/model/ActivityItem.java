package com.sirahub.model;

/**
 * One line of the activity on a dashboard: a notification of the member, a
 * newly published vacancy, an update or article of a connection, or a
 * connection who changed their professional profile.
 */
public class ActivityItem {

    private final String kind;
    private final Notification notification;
    private final Job job;
    private final Post post;
    private final long minutesAgo;
    private NetworkMember person;
    private String href;

    private ActivityItem(String kind, Notification notification, Job job, Post post, NetworkMember person,
            long minutesAgo) {
        this.kind = kind;
        this.notification = notification;
        this.job = job;
        this.post = post;
        this.person = person;
        this.minutesAgo = minutesAgo;
    }

    public static ActivityItem of(Notification notification) {
        return new ActivityItem("note", notification, null, null, null, notification.getMinutesAgo());
    }

    public static ActivityItem of(Job job) {
        return new ActivityItem("job", null, job, null, null, job.getMinutesAgo());
    }

    public static ActivityItem of(Post post) {
        return new ActivityItem("post", null, null, post, post.getAuthor(), post.getMinutesAgo());
    }

    /** A connection who changed their profile; minutesAgo of the member is the time of the change. */
    public static ActivityItem profileOf(NetworkMember member) {
        return new ActivityItem("profile", null, null, null, member, member.getMinutesAgo());
    }

    /** "note", "job", "post" or "profile". */
    public String getKind() {
        return kind;
    }

    /** The notification, or null. */
    public Notification getNotification() {
        return notification;
    }

    /** The vacancy, or null. */
    public Job getJob() {
        return job;
    }

    /** The update or article, or null. */
    public Post getPost() {
        return post;
    }

    /** The member the line is about, for the picture, or null (a vacancy, or a notice from SiraHub). */
    public NetworkMember getPerson() {
        return person;
    }

    public void setPerson(NetworkMember person) {
        this.person = person;
    }

    /** The page the line leads to, inside SiraHub, or null. */
    public String getHref() {
        return href;
    }

    public void setHref(String href) {
        this.href = href;
    }

    public long getMinutesAgo() {
        return minutesAgo;
    }
}
