package com.sirahub.model;

/**
 * One notification of a user. Older notifications keep an English title and
 * message. Network and message notifications store a message key as the title
 * ("notify.connection.request" and so on) and the other member's name as the
 * message, so the page can show them in the reader's language.
 */
public class Notification {

    private static final String KEY_PREFIX = "notify.";

    private int notificationId;
    private String title;
    private String message;
    private String link;
    private boolean read;
    private long minutesAgo;
    /** The member whose action it is about, or 0. */
    private int actorId;
    private String actorName;
    private boolean actorPhoto;
    private String detail;
    private Role actorRole;
    private boolean actorActive;
    private boolean inviteWaiting;
    private boolean actorConnected;
    private boolean actorFollowed;

    public int getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(int notificationId) {
        this.notificationId = notificationId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    /** The message key of the title, or null for a notification with English text. */
    public String getTitleKey() {
        return title != null && title.startsWith(KEY_PREFIX) ? title : null;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getLink() {
        return link;
    }

    public void setLink(String link) {
        this.link = link;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public long getMinutesAgo() {
        return minutesAgo;
    }

    public void setMinutesAgo(long minutesAgo) {
        this.minutesAgo = minutesAgo;
    }

    public int getActorId() {
        return actorId;
    }

    public void setActorId(int actorId) {
        this.actorId = actorId;
    }

    public String getActorName() {
        return actorName;
    }

    public void setActorName(String actorName) {
        this.actorName = actorName;
    }

    /** The actor is an active member with a profile photo. */
    public boolean isActorPhoto() {
        return actorPhoto;
    }

    public void setActorPhoto(boolean actorPhoto) {
        this.actorPhoto = actorPhoto;
    }

    /** The first letter of the actor's name, or "" without an actor. */
    public String getActorInitial() {
        String name = actorName == null ? "" : actorName.strip();
        return name.isEmpty() ? "" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(java.util.Locale.ROOT);
    }

    /**
     * What the notification is about, for its icon and the filter: invite,
     * connected, message, like, comment, repost, interview, application,
     * vacancy or news.
     */
    public String getKind() {
        String key = getTitleKey();
        if (key != null) {
            switch (key) {
                case "notify.connection.request": return "invite";
                case "notify.connection.accepted": return "connected";
                case "notify.message": return "message";
                case "notify.like": return "like";
                case "notify.comment", "notify.reply": return "comment";
                case "notify.repost": return "repost";
                case "notify.mention": return "mention";
                case "notify.follow": return "follow";
                case "notify.milestone": return "milestone";
                case "notify.profile.view": return "view";
                case "notify.company.job", "notify.vacancy.approved", "notify.vacancy.rejected",
                        "notify.vacancy.closed", "notify.vacancy.reopened",
                        "notify.vacancy.deleted", "notify.vacancy.deleted.reason": return "vacancy";
                case "notify.group.request", "notify.group.accepted", "notify.group.post": return "group";
                case "notify.event.attend", "notify.event.cancelled": return "event";
                default: return "news";
            }
        }
        String page = link == null ? "" : link;
        if (page.startsWith("/seeker/interviews") || page.startsWith("/hr/interview")) {
            return "interview";
        }
        if (page.startsWith("/seeker/application") || page.startsWith("/employer/application")
                || page.startsWith("/hr/application")) {
            return "application";
        }
        if (page.startsWith("/employer/vacancy")) {
            return "vacancy";
        }
        return "news";
    }

    /** The group, event, company or position named after the member, or null. */
    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Role getActorRole() {
        return actorRole;
    }

    public void setActorRole(Role actorRole) {
        this.actorRole = actorRole;
    }

    /** The actor's account is active and not hibernated, so their profile and buttons work. */
    public boolean isActorActive() {
        return actorActive;
    }

    public void setActorActive(boolean actorActive) {
        this.actorActive = actorActive;
    }

    /** The actor's connection request to the reader still waits for an answer. */
    public boolean isInviteWaiting() {
        return inviteWaiting;
    }

    public void setInviteWaiting(boolean inviteWaiting) {
        this.inviteWaiting = inviteWaiting;
    }

    public boolean isActorConnected() {
        return actorConnected;
    }

    public void setActorConnected(boolean actorConnected) {
        this.actorConnected = actorConnected;
    }

    /** The reader follows the actor. */
    public boolean isActorFollowed() {
        return actorFollowed;
    }

    public void setActorFollowed(boolean actorFollowed) {
        this.actorFollowed = actorFollowed;
    }

    /** The actor has a public profile page (Job Seekers) that the reader can open. */
    public boolean isActorProfile() {
        return actorId > 0 && actorActive && actorRole == Role.JOB_SEEKER;
    }

    /**
     * The button of the notification card: accept (a waiting invitation),
     * follow (follow back a new follower), message, profile, or view (its page).
     */
    public String getAction() {
        String key = getTitleKey();
        if ("notify.connection.request".equals(key)) {
            return inviteWaiting && actorActive ? "accept" : (isActorProfile() ? "profile" : "none");
        }
        if ("notify.follow".equals(key)) {
            return actorActive && !actorFollowed && !actorConnected ? "follow" : (isActorProfile() ? "profile" : "none");
        }
        if ("notify.connection.accepted".equals(key)) {
            return actorActive ? "message" : "none";
        }
        if ("notify.profile.view".equals(key) || "notify.milestone".equals(key)) {
            return isActorProfile() ? "profile" : "none";
        }
        return link == null || link.isEmpty() ? "none" : "view";
    }
}
