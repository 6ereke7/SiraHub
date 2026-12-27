package com.sirahub.model;

/** One private message between two connected members (Phase 3 of the expansion). */
public class Message {

    private int messageId;
    private int senderId;
    private String body;
    private boolean mine;
    private boolean read;
    private long minutesAgo;
    /** When it was sent, for the time beside it; sentToday: the same day as now. */
    private java.util.Date sentAt;
    private boolean sentToday;
    /** A file or picture sent with it: Image or File, the sender's file name and its size; null without one. */
    private String attachmentType;
    private String attachmentName;
    private int attachmentSize;

    public int getMessageId() {
        return messageId;
    }

    public void setMessageId(int messageId) {
        this.messageId = messageId;
    }

    public int getSenderId() {
        return senderId;
    }

    public void setSenderId(int senderId) {
        this.senderId = senderId;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    /** Sent by the reader. */
    public boolean isMine() {
        return mine;
    }

    public void setMine(boolean mine) {
        this.mine = mine;
    }

    /** Read by the recipient. */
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

    public java.util.Date getSentAt() {
        return sentAt;
    }

    public void setSentAt(java.util.Date sentAt) {
        this.sentAt = sentAt;
    }

    public boolean isSentToday() {
        return sentToday;
    }

    public void setSentToday(boolean sentToday) {
        this.sentToday = sentToday;
    }

    public String getAttachmentType() {
        return attachmentType;
    }

    public void setAttachmentType(String attachmentType) {
        this.attachmentType = attachmentType;
    }

    public boolean isImage() {
        return "Image".equals(attachmentType);
    }

    public boolean isFile() {
        return "File".equals(attachmentType);
    }

    public String getAttachmentName() {
        return attachmentName;
    }

    public void setAttachmentName(String attachmentName) {
        this.attachmentName = attachmentName;
    }

    public int getAttachmentSize() {
        return attachmentSize;
    }

    public void setAttachmentSize(int attachmentSize) {
        this.attachmentSize = attachmentSize;
    }

    /** The size for people: "245 KB" or "1.4 MB". */
    public String getAttachmentSizeText() {
        if (attachmentSize < 1024 * 1024) {
            return Math.max(1, Math.round(attachmentSize / 1024.0)) + " KB";
        }
        return String.format(java.util.Locale.ROOT, "%.1f MB", attachmentSize / (1024.0 * 1024.0));
    }

    /** The file's kind for its icon: PDF, DOCX, XLSX, PPTX or TXT. */
    public String getAttachmentKind() {
        String name = attachmentName == null ? "" : attachmentName;
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toUpperCase(java.util.Locale.ROOT);
    }
}
