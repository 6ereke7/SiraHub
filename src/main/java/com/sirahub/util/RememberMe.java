package com.sirahub.util;

import com.sirahub.model.User;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.logging.Logger;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * The "Remember me" cookie: signs a user in again after the session has ended.
 *
 * The cookie holds the user id, the end date, the token of its signed-in device
 * (DeviceService) and a signature over these and the stored password hash.
 * Signing the device out in Settings makes the cookie worthless too. Nobody can change it or make one without the secret of
 * this server, and a new password makes every older cookie worthless. The
 * cookie never contains the password or its hash.
 *
 * The secret is the setting remember.secret. Without it a random one is used,
 * so everyone has to log in again after Tomcat restarts.
 */
public final class RememberMe {

    private static final Logger LOG = Logger.getLogger(RememberMe.class.getName());

    private static final String COOKIE_NAME = "sirahub.remember";
    private static final Duration LIFETIME = Duration.ofDays(30);
    private static final int MIN_SECRET_LENGTH = 32;
    private static final byte[] SECRET = secret();

    private RememberMe() {
    }

    /** Remembers the user in this browser, on the device of this sign-in. The user must have its password hash. */
    public static void remember(HttpServletRequest request, HttpServletResponse response, User user,
            String deviceToken) {
        long expires = Instant.now().plus(LIFETIME).getEpochSecond();
        String value = user.getUserId() + "." + expires + "." + deviceToken + "."
                + signature(user, expires, deviceToken);
        response.addCookie(cookie(request, value, (int) LIFETIME.toSeconds()));
    }

    /** Deletes the cookie, if the browser sent one. */
    public static void forget(HttpServletRequest request, HttpServletResponse response) {
        if (read(request) != null) {
            response.addCookie(cookie(request, "", 0));
        }
    }

    /** Returns the cookie's value, or null. It is not checked yet. */
    public static String read(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if (COOKIE_NAME.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    /** Returns the user id in an unexpired cookie, or 0. Check the signature with {@link #isValid}. */
    public static int userId(String value) {
        try {
            String[] parts = value.split("\\.", -1);
            if (parts.length == 4 && Long.parseLong(parts[1]) > Instant.now().getEpochSecond()) {
                return Integer.parseInt(parts[0]);
            }
        } catch (NumberFormatException e) {
            // Not a cookie SiraHub made.
        }
        return 0;
    }

    /** True if this server made the cookie for this user and the password is still the same. */
    public static boolean isValid(String value, User user) {
        if (user == null || user.getUserId() != userId(value)) {
            return false;
        }
        String[] parts = value.split("\\.", -1);
        // Constant-time comparison, so timing reveals nothing about the signature.
        return MessageDigest.isEqual(
                signature(user, Long.parseLong(parts[1]), parts[2]).getBytes(StandardCharsets.UTF_8),
                parts[3].getBytes(StandardCharsets.UTF_8));
    }

    /** The device token in a cookie that {@link #isValid} accepted. */
    public static String deviceToken(String value) {
        return value.split("\\.", -1)[2];
    }

    private static Cookie cookie(HttpServletRequest request, String value, int maxAge) {
        Cookie cookie = new Cookie(COOKIE_NAME, value);
        cookie.setPath(request.getContextPath() + "/");
        cookie.setMaxAge(maxAge);
        cookie.setHttpOnly(true);
        cookie.setSecure(request.isSecure());
        return cookie;
    }

    private static String signature(User user, long expires, String deviceToken) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET, "HmacSHA256"));
            String text = user.getUserId() + "." + expires + "." + deviceToken + "." + user.getPasswordHash();
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available.", e);
        }
    }

    private static byte[] secret() {
        String configured = AppSettings.get("remember.secret");
        if (configured.length() >= MIN_SECRET_LENGTH) {
            return configured.getBytes(StandardCharsets.UTF_8);
        }
        LOG.warning("remember.secret is missing or shorter than " + MIN_SECRET_LENGTH
                + " characters in sirahub.properties: \"Remember me\" ends when Tomcat restarts.");
        byte[] random = new byte[32];
        new SecureRandom().nextBytes(random);
        return random;
    }
}
