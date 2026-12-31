package com.sirahub.model;

/**
 * Another member as seen from the signed-in member's network: who they are,
 * and how the two are connected. Only the public parts: never an email,
 * phone number or CV.
 */
public class NetworkMember {

    /** How the reader and this member are connected. */    /** Used SiraHub in the last few minutes (see Presence). */
    private boolean online;

    public enum State {
        NONE, SENT, RECEIVED, CONNECTED
    }

    private int userId;
    private String fullName;
    private Role role;
    private String headline;
    private String companyName;
    private boolean photo;
    private State state = State.NONE;
    private long minutesAgo;

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    /** For EL, which compares enums as text. */
    public String getRoleName() {
        return role == null ? "" : role.name();
    }

    public String getHeadline() {
        return headline;
    }

    public void setHeadline(String headline) {
        this.headline = headline;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public boolean isPhoto() {
        return photo;
    }

    public void setPhoto(boolean photo) {
        this.photo = photo;
    }

    public State getState() {
        return state;
    }

    public String getStateName() {
        return state.name();
    }

    public void setState(State state) {
        this.state = state;
    }

    /** Only Job Seekers have a profile page. */
    public boolean isHasProfile() {
        return role == Role.JOB_SEEKER;
    }

    public String getInitial() {
        return fullName == null || fullName.isBlank() ? "?" : fullName.strip().substring(0, 1).toUpperCase();
    }

    /** Since when the request or connection exists. */
    public long getMinutesAgo() {
        return minutesAgo;
    }

    public void setMinutesAgo(long minutesAgo) {
        this.minutesAgo = minutesAgo;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    // ----- Follow (member_follows): separate from connecting ---------------------------------------

    private boolean followed;
    private boolean openToFollow = true;
    private int mutual;
    private boolean followKnown;

    /** The reader follows this member. */
    public boolean isFollowed() {
        return followed;
    }

    public void setFollowed(boolean followed) {
        this.followed = followed;
        this.followKnown = true;
    }

    /** The member lets everyone follow them (not "connections only"). */
    public boolean isOpenToFollow() {
        return openToFollow;
    }

    public void setOpenToFollow(boolean openToFollow) {
        this.openToFollow = openToFollow;
    }

    /** The follow state was looked up for the reader, so a follow button may be shown. */
    public boolean isFollowKnown() {
        return followKnown;
    }

    /** The reader may follow this member: connections always, others if the member allows it. */
    public boolean isCanFollow() {
        return state == State.CONNECTED || openToFollow;
    }

    /** Connections the reader and this member have in common (suggestions). */
    public int getMutual() {
        return mutual;
    }

    public void setMutual(int mutual) {
        this.mutual = mutual;
    }
}
