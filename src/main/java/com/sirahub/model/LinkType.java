package com.sirahub.model;

/** The kind of a link on a professional profile. Stored as its database text. */
public enum LinkType {
    PORTFOLIO("Portfolio"),
    GITHUB("GitHub"),
    LINKEDIN("LinkedIn"),
    WEBSITE("Website"),
    OTHER("Other");

    private final String dbValue;

    LinkType(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static LinkType fromDbValue(String value) {
        for (LinkType type : values()) {
            if (type.dbValue.equals(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown link type: " + value);
    }
}
