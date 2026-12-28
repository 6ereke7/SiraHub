package com.sirahub.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which preference decides whether a notification is shown and emailed. */
class NotificationTypesTest {

    @Test
    void recruitmentNewsIsAlwaysJobs() {
        assertEquals(NotificationTypes.JOBS, NotificationTypes.typeOf("New application"));
        assertEquals(NotificationTypes.JOBS, NotificationTypes.typeOf(null));
        assertEquals(NotificationTypes.JOBS, NotificationTypes.typeOf(NotificationTypes.VACANCY_APPROVED));
        assertEquals(NotificationTypes.JOBS, NotificationTypes.typeOf(NotificationTypes.VACANCY_DELETED_REASON));
        assertEquals(NotificationTypes.JOBS, NotificationTypes.typeOf(NotificationTypes.ROLE_EMPLOYER));
        assertEquals(NotificationTypes.JOBS, NotificationTypes.typeOf(NotificationTypes.ROLE_HR_MANAGER));
    }

    @Test
    void socialKeysHaveTheirOwnTypes() {
        assertEquals("like", NotificationTypes.typeOf("notify.like"));
        assertEquals("repost", NotificationTypes.typeOf("notify.repost"));
        assertEquals("other", NotificationTypes.typeOf("notify.something.new"));
    }

    @Test
    void vacancyDecisionsAreInTheJobsFilter() {
        assertTrue(NotificationTypes.JOB_KEYS.contains(NotificationTypes.VACANCY_REJECTED));
        assertTrue(NotificationTypes.JOB_KEYS.contains(NotificationTypes.VACANCY_CLOSED));
    }
}
