package com.sirahub.util;

import java.nio.charset.StandardCharsets;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing with BCrypt (NFR-01). Plain passwords are never stored or
 * logged.
 */
public final class PasswordUtil {

    /** BCrypt work factor: each step doubles the time needed to hash. */
    private static final int LOG_ROUNDS = 12;

    /** BCrypt only uses the first 72 bytes of a password. */
    public static final int MAX_BYTES = 72;

    private PasswordUtil() {
    }

    /** Hashes a password with a new random salt. */
    public static String hash(String plainPassword) {
        if (utf8Length(plainPassword) > MAX_BYTES) {
            throw new IllegalArgumentException("Password is longer than " + MAX_BYTES + " bytes.");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(LOG_ROUNDS));
    }

    /** Checks a password against a stored hash. Returns false for a malformed hash. */
    public static boolean matches(String plainPassword, String storedHash) {
        if (plainPassword == null || storedHash == null) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainPassword, storedHash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Length of the text in UTF-8 bytes. */
    public static int utf8Length(String text) {
        return text.getBytes(StandardCharsets.UTF_8).length;
    }
}
