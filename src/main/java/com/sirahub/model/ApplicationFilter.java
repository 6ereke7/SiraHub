package com.sirahub.model;

/** Which applications of a company an HR Manager wants to see. */
public class ApplicationFilter {

    public static final ApplicationFilter ALL = new ApplicationFilter(null, 0, "");

    private final ApplicationStatus status;
    private final int jobId;
    private final String name;

    /**
     * @param status only this status, or null for all
     * @param jobId  only this vacancy, or 0 for all
     * @param name   part of the applicant's name, or "" for all
     */
    public ApplicationFilter(ApplicationStatus status, int jobId, String name) {
        this.status = status;
        this.jobId = jobId;
        this.name = name;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public int getJobId() {
        return jobId;
    }

    public String getName() {
        return name;
    }
}
