package com.hrm.api.accesscontrol.domain;

import com.hrm.api.shared.domain.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Login account. Lockout rules live here so every caller applies them the same way. */
@Entity
@Table(name = "users", indexes = {
    @Index(name = "ix_users_tenant_name", columnList = "tenant_id, full_name"),
    @Index(name = "ix_users_tenant_employee", columnList = "tenant_id, employee_id")
})
public class User extends AuditableEntity {

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "employee_id")
    private UUID employeeId;

    @Column(name = "email", nullable = false, unique = true, length = 200)
    private String email = "";

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName = "";

    @Column(name = "password_hash", nullable = false, length = 500)
    private String passwordHash = "";

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    @Column(name = "is_locked", nullable = false)
    private boolean isLocked;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "lockout_until_utc")
    private Instant lockoutUntilUtc;

    @Column(name = "last_login_at_utc")
    private Instant lastLoginAtUtc;

    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    /** True when the account may authenticate at {@code now}. */
    public boolean canSignIn(Instant now) {
        return isActive && !isLocked && !isTemporarilyLockedOut(now);
    }

    public boolean isTemporarilyLockedOut(Instant now) {
        return lockoutUntilUtc != null && now.isBefore(lockoutUntilUtc);
    }

    public void registerFailedLogin(Instant now, int maxAttempts, Duration lockoutDuration) {
        failedLoginAttempts++;
        if (failedLoginAttempts >= maxAttempts) {
            lockoutUntilUtc = now.plus(lockoutDuration);
            failedLoginAttempts = 0;
        }
    }

    /** Clears manual and temporary locks (administrator password reset). */
    public void unlock() {
        isLocked = false;
        failedLoginAttempts = 0;
        lockoutUntilUtc = null;
    }

    public void registerSuccessfulLogin(Instant now) {
        failedLoginAttempts = 0;
        lockoutUntilUtc = null;
        lastLoginAtUtc = now;
    }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }
    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public boolean isLocked() { return isLocked; }
    public void setLocked(boolean locked) { isLocked = locked; }
    public int getFailedLoginAttempts() { return failedLoginAttempts; }
    public Instant getLockoutUntilUtc() { return lockoutUntilUtc; }
    public Instant getLastLoginAtUtc() { return lastLoginAtUtc; }
    public void setLastLoginAtUtc(Instant lastLoginAtUtc) { this.lastLoginAtUtc = lastLoginAtUtc; }
    public boolean isMustChangePassword() { return mustChangePassword; }
    public void setMustChangePassword(boolean mustChangePassword) { this.mustChangePassword = mustChangePassword; }
}
