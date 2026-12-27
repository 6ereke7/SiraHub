package com.sirahub.util;

import com.sirahub.model.SavedAccount;
import com.sirahub.model.SessionUser;
import com.sirahub.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.List;

/**
 * Signs users in and out of the session (FR-02, FR-03, NFR-06).
 *
 * A session can also hold the other accounts that were signed into in this
 * browser, so the user can switch between them. Only one account is active at
 * a time, and every page reads only the active one: currentUser.
 */
public final class SessionUtil {

    private static final String SESSION_KEY = "sirahub.user";
    private static final String ACCOUNTS_KEY = "sirahub.accounts";
    private static final String SETTINGS_KEY = "sirahub.settings";

    /** The most accounts one browser session can hold, the active one included. */
    public static final int MAX_ACCOUNTS = 5;

    private SessionUtil() {
    }

    /**
     * Starts a new session for the user. The old session is ended first, so a
     * session ID known before login is worthless afterwards. Any other account
     * of the old session is forgotten. The user must have its password hash.
     */
    public static void signIn(HttpServletRequest request, User user) {
        signOut(request);
        refresh(request, user);
        store(request, new ArrayList<>(List.of(SavedAccount.of(user))));
    }

    /**
     * Makes the user the active account and keeps the other accounts of this
     * session. A new session is started all the same, so the new session ID,
     * the new CSRF token and an empty session leave nothing of the account
     * before. The user must have its password hash.
     */
    public static void signInKeeping(HttpServletRequest request, User user) {
        List<SavedAccount> kept = new ArrayList<>(accounts(request));
        SavedAccount account = SavedAccount.of(user);
        int index = indexOf(kept, user.getUserId());
        if (index >= 0) {
            kept.set(index, account);
        } else {
            kept.add(account);
        }
        signOut(request);
        refresh(request, user);
        store(request, kept);
    }

    /** Stores the latest name and role of the user in the session. */
    public static void refresh(HttpServletRequest request, User user) {
        HttpSession session = request.getSession(true);
        session.setAttribute(SESSION_KEY, new SessionUser(user));
        List<SavedAccount> accounts = new ArrayList<>(accounts(request));
        int index = indexOf(accounts, user.getUserId());
        if (index >= 0) {
            accounts.set(index, accounts.get(index).renamed(user));
            store(request, accounts);
        }
    }

    /** After a password change: switching back to this account keeps working. The user must have its hash. */
    public static void rememberPassword(HttpServletRequest request, User user) {
        List<SavedAccount> accounts = new ArrayList<>(accounts(request));
        int index = indexOf(accounts, user.getUserId());
        if (index >= 0) {
            accounts.set(index, SavedAccount.of(user));
            store(request, accounts);
        }
    }

    /** Forgets one account of this session. The active account stays as it is. */
    public static void forget(HttpServletRequest request, int userId) {
        List<SavedAccount> accounts = new ArrayList<>(accounts(request));
        int index = indexOf(accounts, userId);
        if (index >= 0) {
            accounts.remove(index);
            store(request, accounts);
        }
    }

    /** Ends the session and everything stored in it, every account included. */
    public static void signOut(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    /** Returns the signed-in user, or null for a visitor. Never creates a session. */
    /** The Settings choices of the signed-in account, kept by AccessFilter; null until loaded. */
    public static com.sirahub.model.UserSettings settings(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (com.sirahub.model.UserSettings) session.getAttribute(SETTINGS_KEY);
    }

    /** Keeps the choices after loading or saving them. */
    public static void storeSettings(HttpServletRequest request, com.sirahub.model.UserSettings settings) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.setAttribute(SETTINGS_KEY, settings);
        }
    }

    public static SessionUser currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null ? null : (SessionUser) session.getAttribute(SESSION_KEY);
    }

    /** The accounts signed into in this session, in the order they were added. Never null. */
    @SuppressWarnings("unchecked")
    public static List<SavedAccount> accounts(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object accounts = session == null ? null : session.getAttribute(ACCOUNTS_KEY);
        return accounts instanceof List<?> list ? (List<SavedAccount>) list : List.of();
    }

    /** One account of this session, or null. */
    public static SavedAccount account(HttpServletRequest request, int userId) {
        for (SavedAccount account : accounts(request)) {
            if (account.getUserId() == userId) {
                return account;
            }
        }
        return null;
    }

    private static void store(HttpServletRequest request, List<SavedAccount> accounts) {
        request.getSession(true).setAttribute(ACCOUNTS_KEY, List.copyOf(accounts));
    }

    private static int indexOf(List<SavedAccount> accounts, int userId) {
        for (int i = 0; i < accounts.size(); i++) {
            if (accounts.get(i).getUserId() == userId) {
                return i;
            }
        }
        return -1;
    }
}
