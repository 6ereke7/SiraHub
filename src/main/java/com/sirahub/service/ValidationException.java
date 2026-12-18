package com.sirahub.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thrown when submitted data is invalid. Holds one message per form field,
 * so the page can show each message next to its field. A message is a key of
 * the files in src/main/resources/i18n, so it can be shown in both languages.
 */
public class ValidationException extends Exception {

    private static final long serialVersionUID = 1L;

    private final Map<String, String> fieldErrors;

    public ValidationException(Map<String, String> fieldErrors) {
        super("Invalid input in fields: " + fieldErrors.keySet());
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    /** Field name to message, for example "email" to "error.email.invalid". */
    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
