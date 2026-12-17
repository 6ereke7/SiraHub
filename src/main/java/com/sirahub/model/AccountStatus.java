package com.sirahub.model;

/**
 * Account states stored in the users.account_status column.
 */
public enum AccountStatus {

    ACTIVE("Active"),
    INACTIVE("Inactive"),
    BLOCKED("Blocked");

    private final String dbValue;

    AccountStatus(String dbValue) {
        this.dbValue = dbValue;
    }

    /** The value stored in the database, for example "Active". */
    public String getDbValue() {
        return dbValue;
    }

    /** Finds the status for a value read from the database. */
    public static AccountStatus fromDbValue(String value) {
        for (AccountStatus status : values()) {
            if (status.dbValue.equals(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown account status: " + value);
    }
}
