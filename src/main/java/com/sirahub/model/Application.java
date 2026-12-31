package com.sirahub.model;

import java.time.LocalDate;

/** One row of the applications table, with the names of its vacancy, company and Job Seeker. */
public class Application {

    private int applicationId;
    private int jobId;
    private String jobTitle;
    private String companyName;
    private int employerId;
    private int seekerId;
    private String seekerName;
    private String cvFile;
    private String coverLetter;
    private ApplicationStatus status;
    private LocalDate appliedOn;
    private LocalDate updatedOn;

    public int getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(int applicationId) {
        this.applicationId = applicationId;
    }

    public int getJobId() {
        return jobId;
    }

    public void setJobId(int jobId) {
        this.jobId = jobId;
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

    /** The user_id of the Employer who added the vacancy. */
    public int getEmployerId() {
        return employerId;
    }

    public void setEmployerId(int employerId) {
        this.employerId = employerId;
    }

    public int getSeekerId() {
        return seekerId;
    }

    public void setSeekerId(int seekerId) {
        this.seekerId = seekerId;
    }

    public String getSeekerName() {
        return seekerName;
    }

    public void setSeekerName(String seekerName) {
        this.seekerName = seekerName;
    }

    /** The stored CV file as it was when applying: see CvStorage. */
    public String getCvFile() {
        return cvFile;
    }

    public void setCvFile(String cvFile) {
        this.cvFile = cvFile;
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public void setCoverLetter(String coverLetter) {
        this.coverLetter = coverLetter;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }

    public LocalDate getAppliedOn() {
        return appliedOn;
    }

    public void setAppliedOn(LocalDate appliedOn) {
        this.appliedOn = appliedOn;
    }

    /** The day of the last change of status. */
    public LocalDate getUpdatedOn() {
        return updatedOn;
    }

    public void setUpdatedOn(LocalDate updatedOn) {
        this.updatedOn = updatedOn;
    }

    /** True while the Job Seeker may withdraw it (FR-18). */
    public boolean isWithdrawable() {
        return status == ApplicationStatus.SUBMITTED || status == ApplicationStatus.SHORTLISTED;
    }
}
