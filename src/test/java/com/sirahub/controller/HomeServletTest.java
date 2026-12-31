package com.sirahub.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** The salary fields of the vacancy search (FR-11). */
class HomeServletTest {

    @Test
    void salaryAcceptsWholeBirrWithSeparators() {
        assertEquals(25000, HomeServlet.salary("25000"));
        assertEquals(25000, HomeServlet.salary("25,000"));
        assertEquals(1000, HomeServlet.salary(" 1 000 "));
        assertEquals(0, HomeServlet.salary("0"));
    }

    @Test
    void salaryIgnoresAnythingElse() {
        assertNull(HomeServlet.salary(null));
        assertNull(HomeServlet.salary(""));
        assertNull(HomeServlet.salary("abc"));
        assertNull(HomeServlet.salary("-5"));
        assertNull(HomeServlet.salary("12.5"));
        assertNull(HomeServlet.salary("1234567890"));
    }

    @Test
    void salaryIsCappedAtWhatTheDatabaseHolds() {
        assertEquals(99_999_999, HomeServlet.salary("999999999"));
    }
}
