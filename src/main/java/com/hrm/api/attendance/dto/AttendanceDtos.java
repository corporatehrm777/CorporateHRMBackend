package com.hrm.api.attendance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.hrm.api.attendance.domain.AttendanceEnums;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class AttendanceDtos {
    private AttendanceDtos() {}

    public record AttendanceDetailDto(
        UUID id,
        int sequenceOrder,
        AttendanceEnums.AttendanceIntervalType intervalType,
        Instant startUtc,
        Instant endUtc,
        int durationMinutes,
        String notes
    ) {}

    public record AttendanceRecordDto(
        UUID id,
        UUID employeeId,
        String employeeCode,
        String employeeName,
        String departmentName,
        String branchName,
        LocalDate attendanceDate,
        UUID shiftId,
        String shiftNameSnapshot,
        Instant firstPunchInUtc,
        Instant lastPunchOutUtc,
        int grossMinutes,
        int breakMinutes,
        int netWorkingMinutes,
        int lateMinutes,
        int earlyDepartureMinutes,
        int overtimeMinutes,
        AttendanceEnums.AttendanceStatus status,
        boolean isLateArrival,
        boolean isEarlyDeparture,
        boolean hasMissingPunch,
        boolean hasInvalidSequence,
        boolean hasConfigurationException,
        String exceptionNotes,
        boolean isFinalized,
        List<AttendanceDetailDto> details
    ) {}

    public record RawPunchLogDto(
        UUID id,
        UUID employeeId,
        String employeeName,
        String biometricEmployeeCode,
        UUID biometricMachineId,
        Instant punchTimestampUtc,
        LocalDateTime punchLocalTime,
        AttendanceEnums.PunchEventType eventType,
        String source,
        boolean isValidSequence,
        String validationMessage
    ) {}

    /**
     * Web punch. Employees always punch for themselves at server time; {@code employeeId},
     * {@code biometricEmployeeCode} and {@code punchTimestampUtc} are honoured only for callers with
     * {@code attendance.correct} (HR back-office entry, audited).
     */
    public record SubmitPunchRequest(
        UUID employeeId,
        @Size(max = 64) String biometricEmployeeCode,
        Instant punchTimestampUtc,
        @NotNull AttendanceEnums.PunchEventType eventType,
        @Size(max = 64) String source
    ) {}

    /** Module API: one normalized punch coming from a device or vendor API. */
    public record PunchInput(String biometricEmployeeCode, Instant punchTimestampUtc, AttendanceEnums.PunchEventType eventType) {}

    /** Module API: outcome of a punch ingestion batch. */
    public record IngestionResult(int retrieved, int inserted, int duplicates, int unmapped, int rejected) {}

    public record ProcessAttendanceRequest(
        LocalDate fromDate,
        LocalDate toDate,
        UUID employeeId,
        boolean forceRecalculateFinalized
    ) {}

    /** Biometric codes seen on punches that match no employee (ATT-INT-006). */
    public record UnmappedCodeSummary(String biometricEmployeeCode, long punchCount, Instant firstSeenUtc, Instant lastSeenUtc) {}

    public record RemapOutcome(int punchesMapped, int punchesStillUnmapped) {}

    /** Locks a completed period; records with open exceptions block finalization unless explicitly included. */
    public record FinalizeAttendanceRequest(
        @NotNull LocalDate fromDate,
        @NotNull LocalDate toDate,
        UUID branchId,
        UUID departmentId,
        boolean includeRecordsWithExceptions
    ) {}

    public record FinalizeAttendanceResultDto(int recordsFinalized, long recordsWithOpenExceptions) {}

    public record ProcessAttendanceResultDto(
        int employeesEvaluated,
        int recordsCreatedOrUpdated,
        int skippedFinalized,
        int exceptionsFlagged
    ) {}

    public record DirectCorrectAttendanceRequest(
        Instant correctedFirstInUtc,
        Instant correctedLastOutUtc,
        @NotNull AttendanceEnums.AttendanceStatus correctedStatus,
        @Size(max = 400) String reason,
        boolean finalizeRecord
    ) {}

    public record RegularizationRequestDto(
        UUID id,
        UUID employeeId,
        String employeeCode,
        String employeeName,
        UUID attendanceRecordId,
        LocalDate attendanceDate,
        Instant existingFirstInUtc,
        Instant existingLastOutUtc,
        Instant requestedInUtc,
        Instant requestedOutUtc,
        AttendanceEnums.AttendanceStatus requestedStatus,
        String reason,
        String supportingDocumentName,
        AttendanceEnums.RegularizationStatus status,
        UUID managerReviewerId,
        Instant managerReviewedAtUtc,
        UUID hrReviewerId,
        Instant hrReviewedAtUtc,
        String reviewerComment,
        Instant createdAtUtc
    ) {}

    public record SubmitRegularizationRequest(
        @NotNull LocalDate attendanceDate,
        @NotNull Instant requestedInUtc,
        @NotNull Instant requestedOutUtc,
        AttendanceEnums.AttendanceStatus requestedStatus,
        @NotBlank @Size(max = 500) String reason,
        @Size(max = 260) String supportingDocumentName
    ) {}

    public record ReviewRegularizationRequest(boolean approve, @Size(max = 500) String comment) {}

    public record AttendanceAdjustmentDto(
        UUID id,
        UUID attendanceRecordId,
        UUID regularizationRequestId,
        Instant originalFirstInUtc,
        Instant originalLastOutUtc,
        AttendanceEnums.AttendanceStatus originalStatus,
        Instant correctedFirstInUtc,
        Instant correctedLastOutUtc,
        AttendanceEnums.AttendanceStatus correctedStatus,
        UUID adjustedByUserId,
        String adjustmentReason,
        Instant approvedAtUtc
    ) {}
}
