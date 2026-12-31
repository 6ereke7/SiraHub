package com.sirahub.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** The checks before an Admin announcement is sent (FR-45). Invalid input never reaches the database. */
class AnnouncementServiceTest {

    private final AnnouncementService service = new AnnouncementService();

    private Map<String, String> errors(String audience, String subject, String text) {
        return assertThrows(ValidationException.class, () -> service.send(1, audience, subject, text))
                .getFieldErrors();
    }

    @Test
    void everythingMissing() {
        Map<String, String> errors = errors(null, null, null);
        assertEquals("error.announce.audience", errors.get("audience"));
        assertEquals("error.announce.subject", errors.get("subject"));
        assertEquals("error.announce.text", errors.get("text"));
    }

    @Test
    void unknownAudience() {
        assertEquals("error.announce.audience", errors("EVERYONE", "Hello", "Text").get("audience"));
    }

    @Test
    void tooLong() {
        Map<String, String> errors = errors("ALL", "s".repeat(AnnouncementService.MAX_SUBJECT + 1),
                "t".repeat(AnnouncementService.MAX_TEXT + 1));
        assertEquals("error.announce.subject.long", errors.get("subject"));
        assertEquals("error.announce.text.long", errors.get("text"));
    }

    @Test
    void aSubjectMayNotLookLikeASiraHubMessageKey() {
        assertEquals("error.announce.subject", errors("ALL", "notify.vacancy.approved", "x").get("subject"));
    }

    @Test
    void blankTextCountsAsMissing() {
        assertEquals("error.announce.text", errors("JOB_SEEKER", "Hello", "   \n ").get("text"));
    }
}
