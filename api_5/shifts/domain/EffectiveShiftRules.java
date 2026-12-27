package com.hrm.api.shifts.domain;

import java.math.BigDecimal;

/**
 * Attendance rule values for one employee-day: policy overrides applied on top of the assigned
 * shift (a {@code null} policy threshold means "use the shift's value").
 */
public record EffectiveShiftRules(
    int gracePeriodMinutes,
    int breakDurationMinutes,
    int fullDayMinMinutes,
    int halfDayMinMinutes,
    int absentBelowMinutes,
    int earlyPunchWindowMinutes,
    int maxShiftSpanHours,
    int earlyDepartureGraceMinutes,
    Integer lateHalfDayAfterMinutes,
    Integer earlyDepartureHalfDayAfterMinutes,
    ShiftEnums.ShortDayStatus shortDayStatus,
    boolean deductConfiguredBreakIfNoBreakPunch,
    boolean allowMultipleBreaks,
    boolean punchesOverrideNonWorkingDay,
    Integer overtimeThresholdMinutes,
    Integer monthlyLateLimit
) {

    public static EffectiveShiftRules of(Shift shift, ShiftPolicy policy) {
        return new EffectiveShiftRules(
            policy.getGracePeriodMinutes() != null ? policy.getGracePeriodMinutes() : shift.getGracePeriodMinutes(),
            shift.getBreakDurationMinutes(),
            minutes(policy.getFullDayMinHours() != null ? policy.getFullDayMinHours() : shift.getMinHoursFullDay()),
            minutes(policy.getHalfDayMinHours() != null ? policy.getHalfDayMinHours() : shift.getMinHoursHalfDay()),
            minutes(policy.getAbsentBelowHours() != null ? policy.getAbsentBelowHours() : shift.getMinHoursAbsentThreshold()),
            policy.getEarlyPunchWindowMinutes(),
            policy.getMaxShiftSpanHours(),
            policy.getEarlyDepartureGraceMinutes(),
            policy.getLateHalfDayAfterMinutes(),
            policy.getEarlyDepartureHalfDayAfterMinutes(),
            policy.getShortDayStatus(),
            policy.isDeductConfiguredBreakIfNoBreakPunch(),
            policy.isAllowMultipleBreaks(),
            policy.isPunchesOverrideNonWorkingDay(),
            policy.getOvertimeThresholdHours() != null ? minutes(policy.getOvertimeThresholdHours()) : null,
            policy.getMonthlyLateLimit());
    }

    private static int minutes(BigDecimal hours) {
        return hours.multiply(BigDecimal.valueOf(60)).intValue();
    }
}
