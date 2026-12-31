package com.sirahub.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

/**
 * A vacancy: a row of the jobs table with the names of its company and
 * category. The fields from categoryId on are filled in for its
 * Employer and the Admin only.
 */
public class Job {

    private int jobId;
    private String title;
    private String companyName;
    private String categoryName;
    private String location;
    private String employmentType;
    private BigDecimal salaryMin;
    private BigDecimal salaryMax;
    private LocalDate deadline;
    private String description;
    private String requirements;
    private String responsibilities;
    private Integer categoryId;
    private String experienceRequired;
    private String educationRequired;
    private int openings;
    private JobStatus status;
    private boolean expired;
    private LocalDate postedOn;
    private int companyId;
    private int postedBy;
    /** Minutes since the vacancy was published, when a page needs it. */
    private long minutesAgo;

    public int getJobId() {
        return jobId;
    }

    public void setJobId(int jobId) {
        this.jobId = jobId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getEmploymentType() {
        return employmentType;
    }

    public void setEmploymentType(String employmentType) {
        this.employmentType = employmentType;
    }

    public BigDecimal getSalaryMin() {
        return salaryMin;
    }

    public void setSalaryMin(BigDecimal salaryMin) {
        this.salaryMin = salaryMin;
    }

    public BigDecimal getSalaryMax() {
        return salaryMax;
    }

    public void setSalaryMax(BigDecimal salaryMax) {
        this.salaryMax = salaryMax;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRequirements() {
        return requirements;
    }

    public void setRequirements(String requirements) {
        this.requirements = requirements;
    }

    public String getResponsibilities() {
        return responsibilities;
    }

    public void setResponsibilities(String responsibilities) {
        this.responsibilities = responsibilities;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public String getExperienceRequired() {
        return experienceRequired;
    }

    public void setExperienceRequired(String experienceRequired) {
        this.experienceRequired = experienceRequired;
    }

    public String getEducationRequired() {
        return educationRequired;
    }

    public void setEducationRequired(String educationRequired) {
        this.educationRequired = educationRequired;
    }

    public int getOpenings() {
        return openings;
    }

    public void setOpenings(int openings) {
        this.openings = openings;
    }

    public JobStatus getStatus() {
        return status;
    }

    public void setStatus(JobStatus status) {
        this.status = status;
    }

    /** True if an open vacancy has passed its deadline. This is not a stored status (FR-26). */
    public boolean isExpired() {
        return expired;
    }

    public void setExpired(boolean expired) {
        this.expired = expired;
    }

    public LocalDate getPostedOn() {
        return postedOn;
    }

    public void setPostedOn(LocalDate postedOn) {
        this.postedOn = postedOn;
    }

    public int getCompanyId() {
        return companyId;
    }

    public void setCompanyId(int companyId) {
        this.companyId = companyId;
    }

    /** The user_id of the Employer who added the vacancy. */
    public int getPostedBy() {
        return postedBy;
    }

    public void setPostedBy(int postedBy) {
        this.postedBy = postedBy;
    }

    /** True while the vacancy waits for the Admin's decision. */
    public boolean isPending() {
        return status == JobStatus.PENDING_APPROVAL;
    }

    /** What the Employer sees: the status, or EXPIRED. */
    public String getState() {
        return expired ? "EXPIRED" : status.name();
    }

    /** Closing a vacancy is final. */
    public boolean isEditable() {
        return status != JobStatus.CLOSED;
    }

    public boolean isClosable() {
        return status == JobStatus.PENDING_APPROVAL || status == JobStatus.OPEN;
    }

    /** First letter of the company name, shown in place of a logo. */
    public String getCompanyInitial() {
        if (companyName == null || companyName.isBlank()) {
            return "?";
        }
        String name = companyName.strip();
        return name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
    }

    public long getMinutesAgo() {
        return minutesAgo;
    }

    public void setMinutesAgo(long minutesAgo) {
        this.minutesAgo = minutesAgo;
    }
}
