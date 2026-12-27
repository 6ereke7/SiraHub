package com.sirahub.model;

import java.util.List;

/** The profile of a Job Seeker: one row of seeker_profiles with the contact details from users. */
public class SeekerProfile {

    private int userId;
    private String fullName;
    private String email;
    private String phone;
    private String education;
    private String skills;
    private int experienceYears;
    private String cvFile;
    private String headline;
    private String about;
    private String location;
    private String photoFile;
    private String coverFile;
    private boolean openToWork;
    private String openRoles;
    private String openLocations;
    private List<String> openWorkplaces = List.of();
    private String openAudience = "Recruiters";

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

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public int getExperienceYears() {
        return experienceYears;
    }

    public void setExperienceYears(int experienceYears) {
        this.experienceYears = experienceYears;
    }

    /** The stored file of the current CV (see CvStorage), or null. */
    public String getCvFile() {
        return cvFile;
    }

    public void setCvFile(String cvFile) {
        this.cvFile = cvFile;
    }

    public String getHeadline() {
        return headline;
    }

    public void setHeadline(String headline) {
        this.headline = headline;
    }

    public String getAbout() {
        return about;
    }

    public void setAbout(String about) {
        this.about = about;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    /** The random name of the stored profile photo, or null. */
    public String getPhotoFile() {
        return photoFile;
    }

    public void setPhotoFile(String photoFile) {
        this.photoFile = photoFile;
    }

    /** The random name of the stored cover picture, or null. */
    public String getCoverFile() {
        return coverFile;
    }

    public void setCoverFile(String coverFile) {
        this.coverFile = coverFile;
    }

    /** True if the Job Seeker says they are open to work. */
    public boolean isOpenToWork() {
        return openToWork;
    }

    public void setOpenToWork(boolean openToWork) {
        this.openToWork = openToWork;
    }

    /** The positions they look for, for example "Junior developer, Web designer"; or null. */
    public String getOpenRoles() {
        return openRoles;
    }

    public void setOpenRoles(String openRoles) {
        this.openRoles = openRoles;
    }

    /** The places they would work in; or null. */
    public String getOpenLocations() {
        return openLocations;
    }

    public void setOpenLocations(String openLocations) {
        this.openLocations = openLocations;
    }

    /** On-site, Hybrid and Remote, in this order; empty if none was chosen. */
    public List<String> getOpenWorkplaces() {
        return openWorkplaces;
    }

    public void setOpenWorkplaces(List<String> openWorkplaces) {
        this.openWorkplaces = List.copyOf(openWorkplaces);
    }

    /** "Recruiters" (only Employers and HR Managers see it) or "Everyone". */
    public String getOpenAudience() {
        return openAudience;
    }

    public void setOpenAudience(String openAudience) {
        this.openAudience = openAudience;
    }
}
