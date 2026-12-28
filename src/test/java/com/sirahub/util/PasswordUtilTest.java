package com.sirahub.util;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** BCrypt password hashing (NFR-01). */
class PasswordUtilTest {

    @Test
    void hashMatchesOnlyTheRightPassword() {
        String hash = PasswordUtil.hash("Correct horse 7");
        assertTrue(hash.startsWith("$2a$"));
        assertTrue(PasswordUtil.matches("Correct horse 7", hash));
        assertFalse(PasswordUtil.matches("correct horse 7", hash));
    }

    @Test
    void eachHashHasItsOwnSalt() {
        assertNotEquals(PasswordUtil.hash("same password"), PasswordUtil.hash("same password"));
    }

    @Test
    void storedValuesThatAreNotHashesMatchNothing() {
        assertFalse(PasswordUtil.matches("anything", null));
        assertFalse(PasswordUtil.matches("anything", ""));
        assertFalse(PasswordUtil.matches("anything", "!"));
        assertFalse(PasswordUtil.matches("anything", "invited:abc"));
        assertFalse(PasswordUtil.matches(null, PasswordUtil.hash("x")));
    }

    @Test
    void passwordsLongerThanBcryptAllowsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hash("a".repeat(PasswordUtil.MAX_BYTES + 1)));
    }
}
