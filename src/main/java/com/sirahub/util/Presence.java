package com.sirahub.util;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Who is online: members who opened a page of SiraHub in the last few
 * minutes. Kept in memory only, not in the database, so it starts empty when
 * Tomcat starts. An open conversation asks for new messages every few seconds,
 * which keeps its reader online.
 */
public final class Presence {

    /** How long a member counts as online after their last page. */
    private static final long ONLINE_MILLIS = 5 * 60 * 1000L;
    private static final int CLEAN_EVERY = 500;

    private static final Map<Integer, Long> LAST_SEEN = new ConcurrentHashMap<>();
    private static final AtomicInteger TOUCHES = new AtomicInteger();

    private Presence() {
    }

    /** The member just did something. */
    public static void touch(int userId) {
        LAST_SEEN.put(userId, System.currentTimeMillis());
        if (TOUCHES.incrementAndGet() % CLEAN_EVERY == 0) {
            long oldest = System.currentTimeMillis() - ONLINE_MILLIS;
            LAST_SEEN.values().removeIf(time -> time < oldest);
        }
    }

    /** The member signed out: no longer online. */
    public static void leave(int userId) {
        LAST_SEEN.remove(userId);
    }

    public static boolean isOnline(int userId) {
        Long seen = LAST_SEEN.get(userId);
        return seen != null && System.currentTimeMillis() - seen < ONLINE_MILLIS;
    }
}
