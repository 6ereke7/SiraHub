package com.sirahub.model;

import java.io.Serializable;

/**
 * The signed-in user, as kept in the session: only what pages and access
 * checks need, and never the password hash.
 */
public class SessionUser implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int userId;
    private final String fullName;
    private final Role role;

    public SessionUser(User user) {
        this.userId = user.getUserId();
        this.fullName = user.getFullName();
        this.role = user.getRole();
    }

    public int getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    /** For JSP pages. */
    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
