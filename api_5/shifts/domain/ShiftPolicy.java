package com.hrm.api.shifts.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

/**
 * Attendance policy (SRS 5.3 - 5.10, "ShiftPolicies"). It is attached to a shift assignment, so a
 * branch, department or employee can have its own attendance rules (LOC "branch-specific attendance
 * policies"). Threshold fields are optional overrides: when {@code null} the assigned shift's own
 * value applies, so editing a shift is never silently overridden by a default policy.
 */
@Entity
@Table(name = "shift_policies", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "name"}))
public class ShiftPolicy extends TenantScopedEntity {

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "is_default", nullable = false)
    private boolean isDefault;

    @Column(name = "full_day_min_hours", precision = 5, scale = 2)
    private BigDecimal fullDayMinHours;

    @Column(name = "half_day_min_hours", precision = 5, scale = 2)
    private BigDecimal halfDayMinHours;

    @Column(name = "absent_below_hours", precision = 5, scale = 2)
    private BigDecimal absentBelowHours;

    @Column(name = "grace_period_minutes")
    private Integer gracePeriodMinutes;

    /** Late arrivals allowed per month before escalation; {@code null} uses the company setting. */
    @Column(name = "monthly_late_limit")
    private Integer monthlyLateLimit;

    /** Punches up to this many minutes before shift start belong to the shift. */
    @Column(name = "early_punch_window_minutes", nullable = false)
    private int earlyPunchWindowMinutes;

    /** Punches up to this many hours after shift start belong to the shift (overnight / extended shifts). */
    @Column(name = "max_shift_span_hours", nullable = false)
    private int maxShiftSpanHours;

    @Column(name = "early_departure_grace_minutes", nullable = false)
    private int earlyDepartureGraceMinutes;

    /** Late by more than this many minutes turns a full day into a half day; {@code null} disables the rule. */
    @Column(name = "late_half_day_after_minutes")
    private Integer lateHalfDayAfterMinutes;

    /** Leaving more than this many minutes early turns a full day into a half day; {@code null} disables the rule. */
    @Column(name = "early_half_day_after_minutes")
    private Integer earlyDepartureHalfDayAfterMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "short_day_status", nullable = false, length = 32)
    private ShiftEnums.ShortDayStatus shortDayStatus = ShiftEnums.ShortDayStatus.HalfDay;

    @Column(name = "deduct_break_if_no_break_punch", nullable = false)
    private boolean deductConfiguredBreakIfNoBreakPunch;

    @Column(name = "allow_multiple_breaks", nullable = false)
    private boolean allowMultipleBreaks;

    /** When true, punches on a weekly off or holiday produce a worked status instead of the non-working-day status. */
    @Column(name = "punches_override_non_working_day", nullable = false)
    private boolean punchesOverrideNonWorkingDay;

    /** Net hours above which overtime is counted; {@code null} disables overtime calculation. */
    @Column(name = "overtime_threshold_hours", precision = 5, scale = 2)
    private BigDecimal overtimeThresholdHours;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean aDefault) { isDefault = aDefault; }
    public BigDecimal getFullDayMinHours() { return fullDayMinHours; }
    public void setFullDayMinHours(BigDecimal value) { this.fullDayMinHours = value; }
    public BigDecimal getHalfDayMinHours() { return halfDayMinHours; }
    public void setHalfDayMinHours(BigDecimal value) { this.halfDayMinHours = value; }
    public BigDecimal getAbsentBelowHours() { return absentBelowHours; }
    public void setAbsentBelowHours(BigDecimal value) { this.absentBelowHours = value; }
    public Integer getGracePeriodMinutes() { return gracePeriodMinutes; }
    public void setGracePeriodMinutes(Integer value) { this.gracePeriodMinutes = value; }
    public Integer getMonthlyLateLimit() { return monthlyLateLimit; }
    public void setMonthlyLateLimit(Integer value) { this.monthlyLateLimit = value; }
    public int getEarlyPunchWindowMinutes() { return earlyPunchWindowMinutes; }
    public void setEarlyPunchWindowMinutes(int value) { this.earlyPunchWindowMinutes = value; }
    public int getMaxShiftSpanHours() { return maxShiftSpanHours; }
    public void setMaxShiftSpanHours(int value) { this.maxShiftSpanHours = value; }
    public int getEarlyDepartureGraceMinutes() { return earlyDepartureGraceMinutes; }
    public void setEarlyDepartureGraceMinutes(int value) { this.earlyDepartureGraceMinutes = value; }
    public Integer getLateHalfDayAfterMinutes() { return lateHalfDayAfterMinutes; }
    public void setLateHalfDayAfterMinutes(Integer value) { this.lateHalfDayAfterMinutes = value; }
    public Integer getEarlyDepartureHalfDayAfterMinutes() { return earlyDepartureHalfDayAfterMinutes; }
    public void setEarlyDepartureHalfDayAfterMinutes(Integer value) { this.earlyDepartureHalfDayAfterMinutes = value; }
    public ShiftEnums.ShortDayStatus getShortDayStatus() { return shortDayStatus; }
    public void setShortDayStatus(ShiftEnums.ShortDayStatus value) { this.shortDayStatus = value; }
    public boolean isDeductConfiguredBreakIfNoBreakPunch() { return deductConfiguredBreakIfNoBreakPunch; }
    public void setDeductConfiguredBreakIfNoBreakPunch(boolean value) { this.deductConfiguredBreakIfNoBreakPunch = value; }
    public boolean isAllowMultipleBreaks() { return allowMultipleBreaks; }
    public void setAllowMultipleBreaks(boolean value) { this.allowMultipleBreaks = value; }
    public boolean isPunchesOverrideNonWorkingDay() { return punchesOverrideNonWorkingDay; }
    public void setPunchesOverrideNonWorkingDay(boolean value) { this.punchesOverrideNonWorkingDay = value; }
    public BigDecimal getOvertimeThresholdHours() { return overtimeThresholdHours; }
    public void setOvertimeThresholdHours(BigDecimal value) { this.overtimeThresholdHours = value; }
}
