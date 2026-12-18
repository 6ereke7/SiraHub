package com.sirahub.util;

import com.sirahub.model.SessionUser;
import com.sirahub.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** Signs users in and out of the session (FR-02, FR-03, NFR-06). */
public final class SessionUtil {

    private static final String SESSION_KEY = "sirahub.user";

    private SessionUtil() {
    }

    /**
     * Starts a new session for the user. The old session is ended first, so a
     * session ID known before login is worthless afterwards.
     */
    public static void signIn(HttpServletRequest request, User user) {
        signOut(request);
        refresh(request, user);
    }

    /** Stores the latest name and role of the user in the session. */
    public static void refresh(HttpServletRequest request, User user) {
        request.getSession(true).setAttribute(SESSION_KEY, new SessionUser(user));
    }

    /** Ends the session and everything stored in it. */
    public static void signOut(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    /** Returns the signed-in user, or null for a visitor. Never creates a session. */
    public static SessionUser currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (SessionUser) session.getAttribute(SESSION_KEY);
    }
}
