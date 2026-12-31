package com.sirahub.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** The date range of the reports (FR-48). */
class ReportServiceTest {

    @Test
    void noDatesMeansAllTime() {
        ReportService.Range range = ReportService.range(null, " ");
        assertNull(range.from());
        assertNull(range.to());
        assertNull(range.error());
    }

    @Test
    void bothDatesAreRead() {
        ReportService.Range range = ReportService.range("2026-03-01", "2026-03-31");
        assertEquals(LocalDate.of(2026, 3, 1), range.from());
        assertEquals(LocalDate.of(2026, 3, 31), range.to());
        assertNull(range.error());
    }

    @Test
    void oneSideIsEnough() {
        assertEquals(LocalDate.of(2026, 4, 1), ReportService.range("2026-04-01", "").from());
        assertNull(ReportService.range("", "2026-04-30").from());
    }

    @Test
    void reversedDatesAreRefused() {
        ReportService.Range range = ReportService.range("2026-05-01", "2026-04-01");
        assertEquals("error.report.order", range.error());
        assertNull(range.from());
    }

    @Test
    void textThatIsNotADateIsRefused() {
        assertEquals("error.report.date", ReportService.range("2026-13-45", null).error());
        assertEquals("error.report.date", ReportService.range("<script>", null).error());
        assertEquals("error.report.date", ReportService.range("1900-01-01", null).error());
    }
}
