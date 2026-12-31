package com.sirahub.util;

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Time-based one-time codes (RFC 6238) for two-step login, as made by
 * authenticator apps such as Google Authenticator or Microsoft Authenticator:
 * HMAC-SHA1, 6 digits, a new code every 30 seconds. Built on the JDK alone.
 */
public final class Totp {

    /** Seconds each code is valid for. */
    public static final int PERIOD_SECONDS = 30;
    /** Digits in a code. */
    public static final int DIGITS = 6;
    /** Codes one step before or after the current one are accepted too, for a phone clock that is a little off. */
    private static final int WINDOW = 1;

    private static final String BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private Totp() {
    }

    /** A new random secret of 20 bytes (160 bits, as RFC 4226 recommends), in Base32: 32 letters and digits. */
    public static String newSecret() {
        byte[] bytes = new byte[20];
        Tokens.random().nextBytes(bytes);
        return base32(bytes);
    }

    /** The step (30-second slot since 1970) of this moment. */
    public static long step(Instant time) {
        return Math.floorDiv(time.getEpochSecond(), PERIOD_SECONDS);
    }

    /** The code of one step, with leading zeros. */
    public static String code(String secret, long step) {
        byte[] key = fromBase32(secret);
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24) | ((hash[offset + 1] & 0xff) << 16)
                    | ((hash[offset + 2] & 0xff) << 8) | (hash[offset + 3] & 0xff);
            int code = binary % (int) Math.pow(10, DIGITS);
            return String.format(Locale.ROOT, "%0" + DIGITS + "d", code);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA1 is not available.", e);
        }
    }

    /**
     * Checks a code typed by the user against the secret at this moment.
     *
     * @return the step the code belongs to, or -1 if it matches none. The caller
     *         stores the step and refuses codes of that step or earlier, so a
     *         code that was seen cannot be used again.
     */
    public static long verify(String secret, String typed, Instant now) {
        String code = clean(typed);
        if (secret == null || code.length() != DIGITS) {
            return -1;
        }
        long current = step(now);
        for (long step = current - WINDOW; step <= current + WINDOW; step++) {
            // Constant-time comparison, so timing reveals nothing about the code.
            if (java.security.MessageDigest.isEqual(code(secret, step).getBytes(StandardCharsets.US_ASCII),
                    code.getBytes(StandardCharsets.US_ASCII))) {
                return step;
            }
        }
        return -1;
    }

    /** The code without spaces or dashes, which people often type; anything else is kept and so fails. */
    public static String clean(String typed) {
        return typed == null ? "" : typed.replaceAll("[\\s-]", "");
    }

    /** The address that authenticator apps read (from a QR code or a link on the phone). */
    public static String uri(String secret, String accountName) {
        String label = URLEncoder.encode("SiraHub:" + accountName, StandardCharsets.UTF_8).replace("+", "%20");
        return "otpauth://totp/" + label + "?secret=" + secret + "&issuer=SiraHub&algorithm=SHA1&digits=" + DIGITS
                + "&period=" + PERIOD_SECONDS;
    }

    /** The secret in groups of four, easier to type into an app by hand. */
    public static String grouped(String secret) {
        return secret.replaceAll("(.{4})(?!$)", "$1 ");
    }

    static String base32(byte[] bytes) {
        StringBuilder text = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte b : bytes) {
            buffer = (buffer << 8) | (b & 0xff);
            bits += 8;
            while (bits >= 5) {
                text.append(BASE32.charAt((buffer >> (bits - 5)) & 31));
                bits -= 5;
            }
        }
        if (bits > 0) {
            text.append(BASE32.charAt((buffer << (5 - bits)) & 31));
        }
        return text.toString();
    }

    static byte[] fromBase32(String text) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int buffer = 0;
        int bits = 0;
        for (char c : text.toUpperCase(Locale.ROOT).toCharArray()) {
            if (c == '=' || c == ' ') {
                continue;
            }
            int value = BASE32.indexOf(c);
            if (value < 0) {
                throw new IllegalArgumentException("Not a Base32 secret.");
            }
            buffer = (buffer << 5) | value;
            bits += 5;
            if (bits >= 8) {
                out.write((buffer >> (bits - 8)) & 0xff);
                bits -= 8;
            }
        }
        return out.toByteArray();
    }
}
