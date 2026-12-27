package com.hrm.api.shifts.dto;

import com.hrm.api.shifts.domain.Shift;
import com.hrm.api.shifts.domain.ShiftEnums;
import com.hrm.api.shifts.domain.ShiftPolicy;
import com.hrm.api.shifts.domain.WeeklyOffConfiguration;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public final class ShiftDtos {

    private ShiftDtos() {}

    public record ShiftDto(
        UUID id,
        String code,
        String name,
        LocalTime startTime,
        LocalTime endTime,
        int gracePeriodMinutes,
        int breakDurationMinutes,
        BigDecimal expectedWorkingHours,
        BigDecimal minHoursFullDay,
        BigDecimal minHoursHalfDay,
        BigDecimal minHoursAbsentThreshold,
        boolean isOvernight,
        boolean isActive
    ) {}

    public record SaveShiftRequest(
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 150) String name,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @Min(0) @Max(240) int gracePeriodMinutes,
        @Min(0) @Max(480) int breakDurationMinutes,
        @NotNull @DecimalMin("0.5") @DecimalMax("24.0") BigDecimal expectedWorkingHours,
        @NotNull @DecimalMin("0.0") @DecimalMax("24.0") BigDecimal minHoursFullDay,
        @NotNull @DecimalMin("0.0") @DecimalMax("24.0") BigDecimal minHoursHalfDay,
        @NotNull @DecimalMin("0.0") @DecimalMax("24.0") BigDecimal minHoursAbsentThreshold,
        boolean isOvernight,
        boolean isActive
    ) {}

    public record ShiftPolicyDto(
        UUID id,
        String name,
        boolean isDefault,
        BigDecimal fullDayMinHours,
        BigDecimal halfDayMinHours,
        BigDecimal absentBelowHours,
        Integer gracePeriodMinutes,
        Integer monthlyLateLimit,
        int earlyPunchWindowMinutes,
        int maxShiftSpanHours,
        int earlyDepartureGraceMinutes,
        Integer lateHalfDayAfterMinutes,
        Integer earlyDepartureHalfDayAfterMinutes,
        ShiftEnums.ShortDayStatus shortDayStatus,
        boolean deductConfiguredBreakIfNoBreakPunch,
        boolean allowMultipleBreaks,
        boolean punchesOverrideNonWorkingDay,
        BigDecimal overtimeThresholdHours
    ) {}

    /** Threshold fields left empty fall back to the assigned shift's own values. */
    public record SaveShiftPolicyRequest(
        @NotBlank @Size(max = 150) String name,
        boolean isDefault,
        @DecimalMin("0.0") @DecimalMax("24.0") BigDecimal fullDayMinHours,
        @DecimalMin("0.0") @DecimalMax("24.0") BigDecimal halfDayMinHours,
        @DecimalMin("0.0") @DecimalMax("24.0") BigDecimal absentBelowHours,
        @Min(0) @Max(240) Integer gracePeriodMinutes,
        @Min(0) @Max(31) Integer monthlyLateLimit,
        @Min(0) @Max(720) int earlyPunchWindowMinutes,
        @Min(1) @Max(24) int maxShiftSpanHours,
        @Min(0) @Max(240) int earlyDepartureGraceMinutes,
        @Min(0) @Max(480) Integer lateHalfDayAfterMinutes,
        @Min(0) @Max(480) Integer earlyDepartureHalfDayAfterMinutes,
        @NotNull ShiftEnums.ShortDayStatus shortDayStatus,
        boolean deductConfiguredBreakIfNoBreakPunch,
        boolean allowMultipleBreaks,
        boolean punchesOverrideNonWorkingDay,
        @DecimalMin("0.0") @DecimalMax("24.0") BigDecimal overtimeThresholdHours
    ) {}

    public record ShiftAssignmentDto(
        UUID id,
        ShiftEnums.ShiftAssignmentLevel level,
        UUID targetEntityId,
        String targetName,
        UUID shiftId,
        String shiftCode,
        String shiftName,
        UUID rotationId,
        String rotationName,
        UUID shiftPolicyId,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        boolean isActive
    ) {}

    /** Exactly one of {@code shiftId} and {@code rotationId} must be set. */
    public record CreateShiftAssignmentRequest(
        @NotNull ShiftEnums.ShiftAssignmentLevel level,
        UUID targetEntityId,
        UUID shiftId,
        UUID rotationId,
        UUID shiftPolicyId,
        @NotNull LocalDate effectiveFrom,
        LocalDate effectiveTo
    ) {}

    /** Ends an assignment on {@code effectiveTo}; history keeps the original record (SHF-014). */
    public record EndShiftAssignmentRequest(@NotNull LocalDate effectiveTo, @Size(max = 300) String reason) {}

    public record ShiftRotationSlotDto(int slotIndex, UUID shiftId, String shiftCode, String shiftName) {}

    public record ShiftRotationDto(
        UUID id,
        String code,
        String name,
        LocalDate anchorDate,
        boolean isActive,
        List<ShiftRotationSlotDto> slots
    ) {}

    /** {@code slotShiftIds} is the ordered cycle; a {@code null} entry is a rest day. */
    public record SaveShiftRotationRequest(
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 150) String name,
        @NotNull LocalDate anchorDate,
        boolean isActive,
        @NotEmpty @Size(max = 62) List<UUID> slotShiftIds
    ) {}

    public record WeeklyOffConfigDto(
        UUID id,
        ShiftEnums.ShiftAssignmentLevel scopeLevel,
        UUID scopeEntityId,
        boolean sundayOff,
        boolean mondayOff,
        boolean tuesdayOff,
        boolean wednesdayOff,
        boolean thursdayOff,
        boolean fridayOff,
        boolean saturdayOff,
        ShiftEnums.AlternateSaturdayPattern alternateSaturdayPattern
    ) {}

    public record SaveWeeklyOffRequest(
        @NotNull ShiftEnums.ShiftAssignmentLevel scopeLevel,
        UUID scopeEntityId,
        boolean sundayOff,
        boolean mondayOff,
        boolean tuesdayOff,
        boolean wednesdayOff,
        boolean thursdayOff,
        boolean fridayOff,
        boolean saturdayOff,
        @NotNull ShiftEnums.AlternateSaturdayPattern alternateSaturdayPattern
    ) {}

    /** Who a shift is resolved for; decouples shift resolution from the employees module. */
    public record ShiftSubject(UUID employeeId, UUID departmentId, UUID branchId) {}

    /**
     * Outcome of shift resolution for one employee-day. {@code restDay} is true when a rotation
     * schedules no shift for the day; {@code hasConfigurationException} when nothing applies.
     */
    public record ResolvedShiftResult(
        boolean hasConfigurationException,
        ShiftEnums.ShiftAssignmentLevel resolvedFromLevel,
        Shift shift,
        ShiftPolicy policy,
        WeeklyOffConfiguration weeklyOff,
        boolean restDay
    ) {}

    public record EffectiveEmployeeShiftDto(
        UUID employeeId,
        String employeeCode,
        String employeeName,
        LocalDate date,
        boolean hasConfigurationException,
        ShiftEnums.ShiftAssignmentLevel resolvedFromLevel,
        ShiftDto shift,
        boolean isWeeklyOff,
        boolean isRotationRestDay
    ) {}

    public record ShiftAssignmentHistoryDto(
        UUID id,
        ShiftEnums.ShiftAssignmentLevel assignmentLevel,
        UUID targetEntityId,
        UUID employeeId,
        UUID shiftId,
        UUID rotationId,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        String action,
        Instant createdAtUtc
    ) {}
}
