package com.sirahub.model;

import java.time.LocalDateTime;

/**
 * One row of the users table.
 *
 * The password-reset columns are not here: only UserDAO uses them (FR-04).
 */
public class User {

    private int userId;
    private Integer companyId;
    private String fullName;
    private String email;
    private String passwordHash;
    private String phone;
    private Role role;
    private AccountStatus accountStatus;
    private boolean emailVerified;
    private boolean hibernated;
    /** HR Manager added by the Employer who has not chosen a password yet (set only by findHrManagers). */
    private boolean invited;
    /** Their invitation link still works (set only by findHrManagers). */
    private boolean inviteOpen;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public Integer getCompanyId() {
        return companyId;
    }

    public void setCompanyId(Integer companyId) {
        this.companyId = companyId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(AccountStatus accountStatus) {
        this.accountStatus = accountStatus;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    /** Hidden from others by the member until the next sign-in (Settings). */
    public boolean isHibernated() {
        return hibernated;
    }

    public void setHibernated(boolean hibernated) {
        this.hibernated = hibernated;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /** Never prints the password hash. */
    @Override
    public String toString() {
        return "User{userId=" + userId + ", role=" + role + ", accountStatus=" + accountStatus + "}";
    }

    public boolean isInvited() {
        return invited;
    }

    public void setInvited(boolean invited) {
        this.invited = invited;
    }

    public boolean isInviteOpen() {
        return inviteOpen;
    }

    public void setInviteOpen(boolean inviteOpen) {
        this.inviteOpen = inviteOpen;
    }
}
