package com.sirahub.model;

import java.util.List;

/** A conversation page: the other member, the latest messages, and whether the reader may write. */
public class MessageThread {

    private final NetworkMember member;
    private final List<Message> messages;
    private final boolean canSend;

    public MessageThread(NetworkMember member, List<Message> messages, boolean canSend) {
        this.member = member;
        this.messages = messages;
        this.canSend = canSend;
    }

    public NetworkMember getMember() {
        return member;
    }

    public List<Message> getMessages() {
        return messages;
    }

    /** Only connected members write to each other. After a connection ends the history stays readable. */
    public boolean isCanSend() {
        return canSend;
    }
}
