package com.sirahub.model;

/** A conversation in the reader's message list: the other member and the latest message. */
public class Conversation {

    private final NetworkMember member;
    private final Message latest;
    private final int unread;

    public Conversation(NetworkMember member, Message latest, int unread) {
        this.member = member;
        this.latest = latest;
        this.unread = unread;
    }

    public NetworkMember getMember() {
        return member;
    }

    public Message getLatest() {
        return latest;
    }

    /** Messages from the other member the reader has not opened. */
    public int getUnread() {
        return unread;
    }
}
