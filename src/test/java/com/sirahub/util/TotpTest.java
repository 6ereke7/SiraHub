package com.sirahub.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Two-step login codes, checked against the published test values of RFC 6238 (SHA-1, last 6 digits). */
class TotpTest {

    /** The RFC 6238 test key "12345678901234567890" in Base32. */
    private static final String RFC_SECRET = Totp.base32("12345678901234567890".getBytes(StandardCharsets.US_ASCII));

    @Test
    void base32OfTheRfcKey() {
        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", RFC_SECRET);
    }

    @Test
    void codesMatchRfc6238() {
        assertEquals("287082", Totp.code(RFC_SECRET, Totp.step(Instant.ofEpochSecond(59))));
        assertEquals("081804", Totp.code(RFC_SECRET, Totp.step(Instant.ofEpochSecond(1111111109))));
        assertEquals("050471", Totp.code(RFC_SECRET, Totp.step(Instant.ofEpochSecond(1111111111))));
        assertEquals("005924", Totp.code(RFC_SECRET, Totp.step(Instant.ofEpochSecond(1234567890))));
        assertEquals("279037", Totp.code(RFC_SECRET, Totp.step(Instant.ofEpochSecond(2000000000))));
    }

    @Test
    void acceptsTheCurrentAndNeighbouringSteps() {
        Instant now = Instant.ofEpochSecond(1234567890);
        long step = Totp.step(now);
        assertEquals(step, Totp.verify(RFC_SECRET, Totp.code(RFC_SECRET, step), now));
        assertEquals(step - 1, Totp.verify(RFC_SECRET, Totp.code(RFC_SECRET, step - 1), now));
        assertEquals(step + 1, Totp.verify(RFC_SECRET, Totp.code(RFC_SECRET, step + 1), now));
    }

    @Test
    void refusesOldWrongAndMalformedCodes() {
        Instant now = Instant.ofEpochSecond(1234567890);
        long step = Totp.step(now);
        assertEquals(-1, Totp.verify(RFC_SECRET, Totp.code(RFC_SECRET, step - 2), now));
        assertEquals(-1, Totp.verify(RFC_SECRET, "000000".equals(Totp.code(RFC_SECRET, step)) ? "111111" : "000000", now));
        assertEquals(-1, Totp.verify(RFC_SECRET, "12345", now));
        assertEquals(-1, Totp.verify(RFC_SECRET, null, now));
        assertEquals(-1, Totp.verify(null, "123456", now));
    }

    @Test
    void spacesAndDashesInTheCodeAreIgnored() {
        Instant now = Instant.ofEpochSecond(59);
        assertEquals(1, Totp.verify(RFC_SECRET, "287 082", now));
        assertEquals(1, Totp.verify(RFC_SECRET, "287-082", now));
    }

    @Test
    void newSecretsAreRandomBase32OfTwentyBytes() {
        String one = Totp.newSecret();
        String two = Totp.newSecret();
        assertEquals(32, one.length());
        assertTrue(one.matches("[A-Z2-7]{32}"));
        assertTrue(!one.equals(two));
        assertEquals(20, Totp.fromBase32(one).length);
    }

    @Test
    void base32RoundTripAndGrouping() {
        byte[] bytes = {0, 1, 2, (byte) 254, (byte) 255, 42, 7};
        assertEquals(java.util.Arrays.toString(bytes), java.util.Arrays.toString(Totp.fromBase32(Totp.base32(bytes))));
        assertEquals("ABCD EFGH IJ", Totp.grouped("ABCDEFGHIJ"));
    }

    @Test
    void uriForAuthenticatorApps() {
        String uri = Totp.uri("ABCD", "name@example.com");
        assertTrue(uri.startsWith("otpauth://totp/SiraHub%3Aname%40example.com?secret=ABCD&issuer=SiraHub"), uri);
        assertTrue(uri.contains("digits=6") && uri.contains("period=30"), uri);
    }
}
