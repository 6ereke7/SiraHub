package com.sirahub.model;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * An account that somebody signed into in this browser session, so they can
 * switch back to it without the password. Kept only in the session on the
 * server, never in a cookie.
 *
 * It holds a fingerprint of the password hash taken at sign-in: after a
 * password change the fingerprint no longer matches, and switching to the
 * account needs the new password. The hash itself is never kept.
 */
public final class SavedAccount implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int userId;
    private final String fullName;
    private final Role role;
    private final String fingerprint;

    private SavedAccount(int userId, String fullName, Role role, String fingerprint) {
        this.userId = userId;
        this.fullName = fullName;
        this.role = role;
        this.fingerprint = fingerprint;
    }

    /** The account of a user who just proved the password. The user must have its password hash. */
    public static SavedAccount of(User user) {
        return new SavedAccount(user.getUserId(), user.getFullName(), user.getRole(),
                fingerprint(user.getPasswordHash()));
    }

    /** The same account with the latest name and role. */
    public SavedAccount renamed(User user) {
        return new SavedAccount(userId, user.getFullName(), user.getRole(), fingerprint);
    }

    /** True if the password is still the one given at sign-in. Constant time. */
    public boolean matches(String passwordHash) {
        return passwordHash != null && MessageDigest.isEqual(
                fingerprint.getBytes(StandardCharsets.US_ASCII),
                fingerprint(passwordHash).getBytes(StandardCharsets.US_ASCII));
    }

    public int getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    /** The first letter of the name, for the round picture. */
    public String getInitial() {
        String name = fullName == null ? "" : fullName.trim();
        return name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase();
    }

    private static String fingerprint(String passwordHash) {
        if (passwordHash == null) {
            throw new IllegalArgumentException("The password hash is needed to remember an account.");
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(passwordHash.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available.", e);
        }
    }
}
