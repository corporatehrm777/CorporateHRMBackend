package com.hrm.api.platform.domain;

import com.hrm.api.shared.domain.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Single row of platform-wide policies, managed by the Super Admin (SRS 3.1 "Configure global settings"). */
@Entity
@Table(name = "platform_settings")
public class PlatformSetting extends AuditableEntity {

    @Column(name = "default_time_zone_id", nullable = false, length = 64)
    private String defaultTimeZoneId;

    @Column(name = "default_country", nullable = false, length = 64)
    private String defaultCountry;

    @Column(name = "password_min_length", nullable = false)
    private int passwordMinLength;

    @Column(name = "password_max_length", nullable = false)
    private int passwordMaxLength;

    @Column(name = "password_require_uppercase", nullable = false)
    private boolean passwordRequireUppercase;

    @Column(name = "password_require_lowercase", nullable = false)
    private boolean passwordRequireLowercase;

    @Column(name = "password_require_digit", nullable = false)
    private boolean passwordRequireDigit;

    @Column(name = "password_require_special", nullable = false)
    private boolean passwordRequireSpecial;

    @Column(name = "max_failed_logins", nullable = false)
    private int maxFailedLogins;

    @Column(name = "lockout_minutes", nullable = false)
    private int lockoutMinutes;

    public String getDefaultTimeZoneId() { return defaultTimeZoneId; }
    public void setDefaultTimeZoneId(String defaultTimeZoneId) { this.defaultTimeZoneId = defaultTimeZoneId; }
    public String getDefaultCountry() { return defaultCountry; }
    public void setDefaultCountry(String defaultCountry) { this.defaultCountry = defaultCountry; }
    public int getPasswordMinLength() { return passwordMinLength; }
    public void setPasswordMinLength(int passwordMinLength) { this.passwordMinLength = passwordMinLength; }
    public int getPasswordMaxLength() { return passwordMaxLength; }
    public void setPasswordMaxLength(int passwordMaxLength) { this.passwordMaxLength = passwordMaxLength; }
    public boolean isPasswordRequireUppercase() { return passwordRequireUppercase; }
    public void setPasswordRequireUppercase(boolean value) { this.passwordRequireUppercase = value; }
    public boolean isPasswordRequireLowercase() { return passwordRequireLowercase; }
    public void setPasswordRequireLowercase(boolean value) { this.passwordRequireLowercase = value; }
    public boolean isPasswordRequireDigit() { return passwordRequireDigit; }
    public void setPasswordRequireDigit(boolean value) { this.passwordRequireDigit = value; }
    public boolean isPasswordRequireSpecial() { return passwordRequireSpecial; }
    public void setPasswordRequireSpecial(boolean value) { this.passwordRequireSpecial = value; }
    public int getMaxFailedLogins() { return maxFailedLogins; }
    public void setMaxFailedLogins(int maxFailedLogins) { this.maxFailedLogins = maxFailedLogins; }
    public int getLockoutMinutes() { return lockoutMinutes; }
    public void setLockoutMinutes(int lockoutMinutes) { this.lockoutMinutes = lockoutMinutes; }
}
