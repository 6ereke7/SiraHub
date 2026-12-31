package com.sirahub.service;

/** The mail server could not be reached or refused SiraHub. */
public class MailException extends Exception {

    private static final long serialVersionUID = 1L;

    public MailException(String message, Throwable cause) {
        super(message, cause);
    }
}
