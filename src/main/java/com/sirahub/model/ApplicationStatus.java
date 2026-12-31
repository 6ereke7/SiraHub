package com.sirahub.model;

/** Application states stored in the applications.status column. */
public enum ApplicationStatus {

    SUBMITTED("Submitted"),
    SHORTLISTED("Shortlisted"),
    INTERVIEW_SCHEDULED("Interview Scheduled"),
    SELECTED("Selected"),
    REJECTED("Rejected"),
    ON_HOLD("On Hold"),
    WITHDRAWN("Withdrawn");

    private final String dbValue;

    ApplicationStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    /** The value stored in the database, for example "On Hold". */
    public String getDbValue() {
        return dbValue;
    }

    /** Finds the status for a value read from the database. */
    public static ApplicationStatus fromDbValue(String value) {
        for (ApplicationStatus status : values()) {
            if (status.dbValue.equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown application status: " + value);
    }
}
