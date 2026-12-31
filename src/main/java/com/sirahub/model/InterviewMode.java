package com.sirahub.model;

/** How an interview takes place, as stored in the interviews.interview_mode column. */
public enum InterviewMode {

    ONLINE("Online"),
    IN_PERSON("In-person"),
    PHONE("Phone");

    private final String dbValue;

    InterviewMode(String dbValue) {
        this.dbValue = dbValue;
    }

    /** The value stored in the database, for example "In-person". */
    public String getDbValue() {
        return dbValue;
    }

    /** Finds the mode for a value read from the database. */
    public static InterviewMode fromDbValue(String value) {
        for (InterviewMode mode : values()) {
            if (mode.dbValue.equals(value)) {
                return mode;
            }
        }
        throw new IllegalArgumentException("Unknown interview mode: " + value);
    }
}
