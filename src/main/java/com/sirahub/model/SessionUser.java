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
    private final Integer companyId;

    public SessionUser(User user) {
        this.userId = user.getUserId();
        this.fullName = user.getFullName();
        this.role = user.getRole();
        this.companyId = user.getCompanyId();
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

    /** The company of an Employer or HR Manager. Otherwise null. */
    public Integer getCompanyId() {
        return companyId;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isJobSeeker() {
        return role == Role.JOB_SEEKER;
    }

    public boolean isEmployer() {
        return role == Role.EMPLOYER;
    }

    public boolean isHrManager() {
        return role == Role.HR_MANAGER;
    }
}
