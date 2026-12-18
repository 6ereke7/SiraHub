package com.sirahub.util;

import java.io.Console;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.regex.Pattern;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing with BCrypt (NFR-01). Plain passwords are never stored or
 * logged.
 *
 * Run as a program, it creates the hash for an installation's private admin
 * password: see DOC/setup-database.md, step 3.
 */
public final class PasswordUtil {

    /** BCrypt work factor: each step doubles the time needed to hash. */
    private static final int LOG_ROUNDS = 12;

    /** BCrypt only uses the first 72 bytes of a password. */
    public static final int MAX_BYTES = 72;

    /** Shape of a complete BCrypt hash that jBCrypt can check. */
    private static final Pattern BCRYPT_HASH =
            Pattern.compile("\\$2a\\$\\d{2}\\$[./A-Za-z0-9]{53}");

    /** Shortest admin password the setup program accepts. */
    private static final int MIN_ADMIN_LENGTH = 8;

    private PasswordUtil() {
    }

    /** Hashes a password with a new random salt. */
    public static String hash(String plainPassword) {
        if (utf8Length(plainPassword) > MAX_BYTES) {
            throw new IllegalArgumentException("Password is longer than " + MAX_BYTES + " bytes.");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(LOG_ROUNDS));
    }

    /**
     * Checks a password against a stored hash. Returns false when the stored
     * value is missing, empty or not a complete BCrypt hash.
     */
    public static boolean matches(String plainPassword, String storedHash) {
        if (plainPassword == null || storedHash == null
                || !BCRYPT_HASH.matcher(storedHash).matches()) {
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

    /**
     * Setup program: asks for a new admin password without showing it, and
     * prints the SQL command that stores its hash. The password is never
     * printed, saved or accepted as a command-line argument.
     */
    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.err.println("Run this in a normal terminal window, so the password can be typed hidden.");
            System.exit(1);
        }
        char[] first = console.readPassword("New admin password: ");
        char[] second = console.readPassword("Type it again: ");
        String problem = adminPasswordProblem(first, second);
        if (problem != null) {
            System.err.println(problem);
            System.exit(1);
        }
        String hash = hash(new String(first));
        Arrays.fill(first, ' ');
        Arrays.fill(second, ' ');
        console.printf("%nRun this in MySQL:%n%nUPDATE sirahub_db.users SET password_hash = '%s'"
                + " WHERE email = 'admin@example.com' AND role = 'Admin';%n", hash);
    }

    /** Returns what is wrong with the typed admin password, or null if it is fine. */
    private static String adminPasswordProblem(char[] first, char[] second) {
        if (first == null || second == null) {
            return "Cancelled.";
        }
        if (first.length < MIN_ADMIN_LENGTH) {
            return "The password must be at least " + MIN_ADMIN_LENGTH + " characters.";
        }
        if (utf8Length(new String(first)) > MAX_BYTES) {
            return "The password is too long. Use at most " + MAX_BYTES + " bytes.";
        }
        if (!Arrays.equals(first, second)) {
            return "The passwords do not match.";
        }
        return null;
    }
}
