package com.sirahub.service;

import com.sirahub.model.Role;

/**
 * Which role changes an Admin may make (FR-40). Only between Employer and HR
 * Manager of the same company: both work for the company, and its vacancies and
 * applications stay where they are. Other changes are refused, because the data
 * of the roles differs. A Job Seeker has a CV, applications and a professional
 * profile, a company account has none of these, and an Admin account can only
 * be made by the installation itself. Such a person registers a new account.
 */
public final class RoleChangePolicy {

    /** Why a change is refused, or OK. */
    public enum Result { OK, SAME, NOT_ALLOWED, NO_COMPANY, INVITED, LAST_EMPLOYER, CHANGED_MEANWHILE, MISSING }

    private RoleChangePolicy() {
    }

    /**
     * Checks a change.
     *
     * @param seen           the role the Admin saw on the page
     * @param current        the role in the database now
     * @param companyId      the account's company, 0 for none
     * @param invited        an HR Manager who has not chosen a password yet
     * @param otherEmployers the company's other active Employers who can sign in
     */
    public static Result check(Role seen, Role current, Role to, int companyId, boolean invited, int otherEmployers) {
        if (current == null) {
            return Result.MISSING;
        }
        if (seen != current) {
            return Result.CHANGED_MEANWHILE;
        }
        if (to == current) {
            return Result.SAME;
        }
        if (!isCompanyRole(current) || !isCompanyRole(to)) {
            return Result.NOT_ALLOWED;
        }
        if (companyId <= 0) {
            return Result.NO_COMPANY;
        }
        if (invited) {
            return Result.INVITED;
        }
        if (current == Role.EMPLOYER && otherEmployers < 1) {
            return Result.LAST_EMPLOYER;
        }
        return Result.OK;
    }

    /** The role this account could get, or null if its role cannot be changed. */
    public static Role otherRole(Role current) {
        return switch (current) {
            case EMPLOYER -> Role.HR_MANAGER;
            case HR_MANAGER -> Role.EMPLOYER;
            default -> null;
        };
    }

    private static boolean isCompanyRole(Role role) {
        return role == Role.EMPLOYER || role == Role.HR_MANAGER;
    }
}
