package com.sirahub.model;

import java.util.Locale;

/**
 * A group of members (table member_groups) as one reader sees it: the group,
 * how many members it has, and the reader's own place in it.
 */
public class Group {

    private int groupId;
    private String name;
    private String description;
    private String rules;
    private String privacy;
    private int ownerId;
    private String ownerName;
    private int members;
    private int requests;
    /** The reader's role (Owner, Admin, Member) or null. */
    private String myRole;
    /** The reader's status (Requested, Member) or null. */
    private String myStatus;
    private long minutesAgo;

    public int getGroupId() {
        return groupId;
    }

    public void setGroupId(int groupId) {
        this.groupId = groupId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRules() {
        return rules;
    }

    public void setRules(String rules) {
        this.rules = rules;
    }

    public String getPrivacy() {
        return privacy;
    }

    public void setPrivacy(String privacy) {
        this.privacy = privacy;
    }

    public boolean isPrivate() {
        return "Private".equals(privacy);
    }

    public int getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(int ownerId) {
        this.ownerId = ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public int getMembers() {
        return members;
    }

    public void setMembers(int members) {
        this.members = members;
    }

    /** Requests to join that wait for an owner or admin (filled in for them only). */
    public int getRequests() {
        return requests;
    }

    public void setRequests(int requests) {
        this.requests = requests;
    }

    public String getMyRole() {
        return myRole;
    }

    public void setMyRole(String myRole) {
        this.myRole = myRole;
    }

    public String getMyStatus() {
        return myStatus;
    }

    public void setMyStatus(String myStatus) {
        this.myStatus = myStatus;
    }

    public boolean isMember() {
        return "Member".equals(myStatus);
    }

    public boolean isRequested() {
        return "Requested".equals(myStatus);
    }

    public boolean isOwner() {
        return isMember() && "Owner".equals(myRole);
    }

    /** An owner or admin: accepts requests, removes posts and members. */
    public boolean isManager() {
        return isMember() && ("Owner".equals(myRole) || "Admin".equals(myRole));
    }

    /** The reader may read the posts and the member list. */
    public boolean isReadable() {
        return !isPrivate() || isMember();
    }

    public long getMinutesAgo() {
        return minutesAgo;
    }

    public void setMinutesAgo(long minutesAgo) {
        this.minutesAgo = minutesAgo;
    }

    /** The first letter of the name, shown as the group's picture. */
    public String getInitial() {
        String n = name == null ? "" : name.strip();
        return n.isEmpty() ? "" : n.substring(0, n.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
    }
}
