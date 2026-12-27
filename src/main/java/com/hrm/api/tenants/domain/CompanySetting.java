package com.hrm.api.tenants.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Company-level configuration (TEN-007/008, SRS 5.4, 5.9, 14). Initial values come from {@code hrm.provisioning.company-settings}. */
@Entity
@Table(name = "company_settings", uniqueConstraints = @UniqueConstraint(name = "ux_company_settings_tenant", columnNames = "tenant_id"))
public class CompanySetting extends TenantScopedEntity {

    @Column(name = "default_time_zone_id", nullable = false, length = 64)
    private String defaultTimeZoneId;

    @Column(name = "monthly_late_arrival_limit", nullable = false)
    private int monthlyLateArrivalLimit;

    @Enumerated(EnumType.STRING)
    @Column(name = "late_escalation", nullable = false, length = 32)
    private TenantEnums.LateEscalation lateEscalation;

    @Column(name = "duplicate_punch_window_seconds", nullable = false)
    private int duplicatePunchWindowSeconds;

    /** Default sync interval for biometric configurations that do not set their own. */
    @Column(name = "attendance_auto_sync_interval_minutes", nullable = false)
    private int attendanceAutoSyncIntervalMinutes;

    @Column(name = "enable_email_notifications", nullable = false)
    private boolean enableEmailNotifications;

    @Column(name = "enable_birthday_visibility", nullable = false)
    private boolean enableBirthdayVisibility;

    @Column(name = "enable_work_anniversary_visibility", nullable = false)
    private boolean enableWorkAnniversaryVisibility;

    /** Default leave approval chain for policies that do not set one (PND-009). */
    @Column(name = "require_hr_approval_for_leave", nullable = false)
    private boolean requireHrApprovalForLeave;

    @Column(name = "require_hr_approval_for_regularization", nullable = false)
    private boolean requireHrApprovalForRegularization;

    /** Optional holidays an employee may pick per calendar year (PND-010). */
    @Column(name = "max_optional_holidays_per_year", nullable = false)
    private int maxOptionalHolidaysPerYear;

    public String getDefaultTimeZoneId() { return defaultTimeZoneId; }
    public void setDefaultTimeZoneId(String value) { this.defaultTimeZoneId = value; }
    public int getMonthlyLateArrivalLimit() { return monthlyLateArrivalLimit; }
    public void setMonthlyLateArrivalLimit(int value) { this.monthlyLateArrivalLimit = value; }
    public TenantEnums.LateEscalation getLateEscalation() { return lateEscalation; }
    public void setLateEscalation(TenantEnums.LateEscalation value) { this.lateEscalation = value; }
    public int getDuplicatePunchWindowSeconds() { return duplicatePunchWindowSeconds; }
    public void setDuplicatePunchWindowSeconds(int value) { this.duplicatePunchWindowSeconds = value; }
    public int getAttendanceAutoSyncIntervalMinutes() { return attendanceAutoSyncIntervalMinutes; }
    public void setAttendanceAutoSyncIntervalMinutes(int value) { this.attendanceAutoSyncIntervalMinutes = value; }
    public boolean isEnableEmailNotifications() { return enableEmailNotifications; }
    public void setEnableEmailNotifications(boolean value) { this.enableEmailNotifications = value; }
    public boolean isEnableBirthdayVisibility() { return enableBirthdayVisibility; }
    public void setEnableBirthdayVisibility(boolean value) { this.enableBirthdayVisibility = value; }
    public boolean isEnableWorkAnniversaryVisibility() { return enableWorkAnniversaryVisibility; }
    public void setEnableWorkAnniversaryVisibility(boolean value) { this.enableWorkAnniversaryVisibility = value; }
    public boolean isRequireHrApprovalForLeave() { return requireHrApprovalForLeave; }
    public void setRequireHrApprovalForLeave(boolean value) { this.requireHrApprovalForLeave = value; }
    public boolean isRequireHrApprovalForRegularization() { return requireHrApprovalForRegularization; }
    public void setRequireHrApprovalForRegularization(boolean value) { this.requireHrApprovalForRegularization = value; }
    public int getMaxOptionalHolidaysPerYear() { return maxOptionalHolidaysPerYear; }
    public void setMaxOptionalHolidaysPerYear(int value) { this.maxOptionalHolidaysPerYear = value; }
}
