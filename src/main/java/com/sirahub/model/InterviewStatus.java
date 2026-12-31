package com.sirahub.model;

/**
 * Interview states stored in the interviews.interview_status column. A
 * rescheduled interview stays "Scheduled".
 */
public enum InterviewStatus {

    SCHEDULED("Scheduled"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String dbValue;

    InterviewStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    /** The value stored in the database, for example "Scheduled". */
    public String getDbValue() {
        return dbValue;
    }

    /** Finds the status for a value read from the database. */
    public static InterviewStatus fromDbValue(String value) {
        for (InterviewStatus status : values()) {
            if (status.dbValue.equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown interview status: " + value);
    }
}
