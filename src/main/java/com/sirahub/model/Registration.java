package com.sirahub.model;

/**
 * What a visitor entered in the registration form, not checked yet. The
 * company name is used for an Employer only.
 */
public record Registration(Role role, String fullName, String email, String companyName,
        String password, String confirmPassword, boolean termsAccepted) {

    /** Never prints the passwords. */
    @Override
    public String toString() {
        return "Registration{role=" + role + "}";
    }
}
