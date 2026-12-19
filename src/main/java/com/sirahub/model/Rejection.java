package com.sirahub.model;

import java.time.LocalDate;

/** Why and when the Admin rejected a vacancy. */
public class Rejection {

    private final String reason;
    private final LocalDate date;

    public Rejection(String reason, LocalDate date) {
        this.reason = reason;
        this.date = date;
    }

    public String getReason() {
        return reason;
    }

    public LocalDate getDate() {
        return date;
    }
}
