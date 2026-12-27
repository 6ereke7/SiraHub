package com.sirahub.model;

/** What waits for a member: connection requests, unread messages and unread notifications. */
public class MemberCounts {

    private final int invitations;
    private final int messages;
    private final int notifications;

    public MemberCounts(int invitations, int messages, int notifications) {
        this.invitations = invitations;
        this.messages = messages;
        this.notifications = notifications;
    }

    public int getInvitations() {
        return invitations;
    }

    public int getMessages() {
        return messages;
    }

    public int getNotifications() {
        return notifications;
    }
}
