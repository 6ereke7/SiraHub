package com.sirahub.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Reads the fields of a submitted form and collects one error per field
 * (NFR-08, NFR-16). An optional field that is empty becomes null, like an
 * empty column in the database.
 */
class FormInput {

    /** Control characters. Long texts may contain line breaks and tabs. */
    private static final Pattern CONTROL_CHARS = Pattern.compile("\\p{Cntrl}");
    private static final Pattern CONTROL_CHARS_IN_TEXT = Pattern.compile("[\\p{Cntrl}&&[^\n\t]]");

    private final Map<String, String> input;
    private final Map<String, String> errors = new LinkedHashMap<>();

    FormInput(Map<String, String> input) {
        this.input = input;
    }

    /** One line: runs of spaces become one space. */
    String line(String field, int maxLength, boolean required) {
        String value = input.getOrDefault(field, "").strip().replaceAll("\\s+", " ");
        return check(field, value, maxLength, required, CONTROL_CHARS);
    }

    /** A longer text that keeps its line breaks. */
    String text(String field, int maxLength, boolean required) {
        String value = input.getOrDefault(field, "").replace("\r\n", "\n").replace('\r', '\n').strip();
        return check(field, value, maxLength, required, CONTROL_CHARS_IN_TEXT);
    }

    void error(String field, String message) {
        errors.putIfAbsent(field, message);
    }

    void throwIfInvalid() throws ValidationException {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private String check(String field, String value, int maxLength, boolean required, Pattern forbidden) {
        if (value.isEmpty()) {
            if (required) {
                error(field, "error.required");
            }
            return null;
        }
        if (value.codePointCount(0, value.length()) > maxLength) {
            error(field, "error.tooLong");
        } else if (forbidden.matcher(value).find()) {
            error(field, "error.characters");
        }
        return value;
    }
}
