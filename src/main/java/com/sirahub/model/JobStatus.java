package com.sirahub.model;

/**
 * Vacancy states stored in the jobs.status column. "Expired" is not one of
 * them: see {@link Job#isExpired()}.
 */
public enum JobStatus {

    PENDING_APPROVAL("Pending Approval"),
    OPEN("Open"),
    CLOSED("Closed"),
    REJECTED("Rejected");

    private final String dbValue;

    JobStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    /** The value stored in the database, for example "Pending Approval". */
    public String getDbValue() {
        return dbValue;
    }

    /** Finds the status for a value read from the database. */
    public static JobStatus fromDbValue(String value) {
        for (JobStatus status : values()) {
            if (status.dbValue.equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown vacancy status: " + value);
    }
}
