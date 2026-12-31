package com.sirahub.model;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * An interview for an application, with what a list needs to know about the
 * application. The score and the notes are only for HR Managers: they stay
 * null when a Job Seeker reads their interviews.
 */
public class Interview {

    /** Interview times are the local time in Ethiopia, whatever the clock of the server says. */
    public static final ZoneId ZONE = ZoneId.of("Africa/Addis_Ababa");

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private int interviewId;
    private int applicationId;
    private String jobTitle;
    private String companyName;
    private String seekerName;
    private LocalDateTime startsAt;
    private InterviewMode mode;
    private String location;
    private String meetingLink;
    private InterviewStatus status;
    private Integer score;
    private String notes;

    public int getInterviewId() {
        return interviewId;
    }

    public void setInterviewId(int interviewId) {
        this.interviewId = interviewId;
    }

    public int getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(int applicationId) {
        this.applicationId = applicationId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getSeekerName() {
        return seekerName;
    }

    public void setSeekerName(String seekerName) {
        this.seekerName = seekerName;
    }

    /** Date and time in Ethiopia. */
    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public void setStartsAt(LocalDateTime startsAt) {
        this.startsAt = startsAt;
    }

    /** The time for pages and forms, for example "14:30". */
    public String getTime() {
        return TIME.format(startsAt);
    }

    public InterviewMode getMode() {
        return mode;
    }

    public void setMode(InterviewMode mode) {
        this.mode = mode;
    }

    /** The place of an in-person interview. Otherwise null. */
    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    /** The address of an online interview. Otherwise null. */
    public String getMeetingLink() {
        return meetingLink;
    }

    public void setMeetingLink(String meetingLink) {
        this.meetingLink = meetingLink;
    }

    public InterviewStatus getStatus() {
        return status;
    }

    public void setStatus(InterviewStatus status) {
        this.status = status;
    }

    /** From 1 to 10, or null before the evaluation. */
    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isPlanned() {
        return status == InterviewStatus.SCHEDULED;
    }

    /** True once the interview has begun, so it can be evaluated. */
    public boolean isStarted() {
        return !startsAt.isAfter(LocalDateTime.now(ZONE));
    }
}
