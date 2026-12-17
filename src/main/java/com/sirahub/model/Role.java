package com.sirahub.model;

/**
 * The four SiraHub roles (FR-05). Each constant keeps the exact text stored
 * in the users.role column.
 */
public enum Role {

    ADMIN("Admin"),
    JOB_SEEKER("Job Seeker"),
    EMPLOYER("Employer"),
    HR_MANAGER("HR Manager");

    private final String dbValue;

    Role(String dbValue) {
        this.dbValue = dbValue;
    }

    /** The value stored in the database, for example "Job Seeker". */
    public String getDbValue() {
        return dbValue;
    }

    /** Finds the role for a value read from the database. */
    public static Role fromDbValue(String value) {
        for (Role role : values()) {
            if (role.dbValue.equals(value)) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown role: " + value);
    }
}
