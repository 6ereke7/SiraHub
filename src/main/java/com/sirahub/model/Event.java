package com.sirahub.model;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/** An event that a member organises (table events), as one reader sees it. */
public class Event {

    private static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private int eventId;
    private NetworkMember organizer;
    private String title;
    private String description;
    private String format;
    private String location;
    private String onlineLink;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private boolean banner;
    private boolean cancelled;
    private int interested;
    private int attending;
    /** Interested, Attending, or null. */
    private String myResponse;
    private boolean mine;
    private int connectionsGoing;

    public int getEventId() {
        return eventId;
    }

    public void setEventId(int eventId) {
        this.eventId = eventId;
    }

    public NetworkMember getOrganizer() {
        return organizer;
    }

    public void setOrganizer(NetworkMember organizer) {
        this.organizer = organizer;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    /** Online or In person. */
    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public boolean isOnline() {
        return "Online".equals(format);
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getOnlineLink() {
        return onlineLink;
    }

    public void setOnlineLink(String onlineLink) {
        this.onlineLink = onlineLink;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public void setStartsAt(LocalDateTime startsAt) {
        this.startsAt = startsAt;
    }

    public LocalDateTime getEndsAt() {
        return endsAt;
    }

    public void setEndsAt(LocalDateTime endsAt) {
        this.endsAt = endsAt;
    }

    /** For fmt:formatDate. */
    public Date getStartsDate() {
        return startsAt == null ? null : Date.from(startsAt.atZone(ZoneId.systemDefault()).toInstant());
    }

    public Date getEndsDate() {
        return endsAt == null ? null : Date.from(endsAt.atZone(ZoneId.systemDefault()).toInstant());
    }

    /** The values of the form's date and time fields. */
    public String getStartsInput() {
        return startsAt == null ? "" : startsAt.format(INPUT);
    }

    public String getEndsInput() {
        return endsAt == null ? "" : endsAt.format(INPUT);
    }

    /** It has ended (or, without an end, started). */
    public boolean isPast() {
        LocalDateTime end = endsAt != null ? endsAt : startsAt;
        return end != null && end.isBefore(LocalDateTime.now());
    }

    public boolean isSameDay() {
        return endsAt != null && startsAt != null && endsAt.toLocalDate().equals(startsAt.toLocalDate());
    }

    public boolean isBanner() {
        return banner;
    }

    public void setBanner(boolean banner) {
        this.banner = banner;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public int getInterested() {
        return interested;
    }

    public void setInterested(int interested) {
        this.interested = interested;
    }

    public int getAttending() {
        return attending;
    }

    public void setAttending(int attending) {
        this.attending = attending;
    }

    public String getMyResponse() {
        return myResponse;
    }

    public void setMyResponse(String myResponse) {
        this.myResponse = myResponse;
    }

    public boolean isGoing() {
        return "Attending".equals(myResponse);
    }

    public boolean isInterestedMe() {
        return "Interested".equals(myResponse);
    }

    /** The reader organises it. */
    public boolean isMine() {
        return mine;
    }

    public void setMine(boolean mine) {
        this.mine = mine;
    }

    /** The reader's connections who attend. */
    public int getConnectionsGoing() {
        return connectionsGoing;
    }

    public void setConnectionsGoing(int connectionsGoing) {
        this.connectionsGoing = connectionsGoing;
    }

    /** The online link is shown to the organiser and to members who attend. */
    public boolean isLinkVisible() {
        return isOnline() && !cancelled && (mine || isGoing());
    }
}
