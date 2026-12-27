package com.hrm.api.leave.dto;

import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.leave.domain.LeaveEnums;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class LeaveDtos {

    private LeaveDtos() {}

    public record LeaveTypeDto(
        UUID id,
        String code,
        String name,
        boolean isPaid,
        boolean requiresDocument,
        boolean isActive
    ) {}

    public record SaveLeaveTypeRequest(
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 150) String name,
        boolean isPaid,
        boolean requiresDocument,
        boolean isActive
    ) {}

    public record LeavePolicyDto(
        UUID id,
        UUID leaveTypeId,
        String leaveTypeName,
        String name,
        BigDecimal annualEntitlement,
        LeaveEnums.LeaveAccrualFrequency accrualFrequency,
        BigDecimal maxCarryForward,
        boolean allowHalfDay,
        boolean allowNegativeBalance,
        boolean allowCancellationAfterApproval,
        /** {@code null} means the company default approval chain applies. */
        LeaveEnums.LeaveApprovalLevels approvalLevels,
        int minNoticeDays,
        EmployeeEnums.EmploymentType applicableEmploymentType,
        boolean requireConfirmedProbation,
        boolean countWeeklyOffsAsLeave,
        boolean countHolidaysAsLeave
    ) {}

    public record SaveLeavePolicyRequest(
        @NotNull UUID leaveTypeId,
        @NotBlank @Size(max = 150) String name,
        @NotNull @DecimalMin("0.0") @DecimalMax("366.0") BigDecimal annualEntitlement,
        @NotNull LeaveEnums.LeaveAccrualFrequency accrualFrequency,
        @NotNull @DecimalMin("0.0") @DecimalMax("366.0") BigDecimal maxCarryForward,
        boolean allowHalfDay,
        boolean allowNegativeBalance,
        boolean allowCancellationAfterApproval,
        LeaveEnums.LeaveApprovalLevels approvalLevels,
        @Min(0) @Max(365) int minNoticeDays,
        EmployeeEnums.EmploymentType applicableEmploymentType,
        boolean requireConfirmedProbation,
        boolean countWeeklyOffsAsLeave,
        boolean countHolidaysAsLeave
    ) {}

    public record LeaveBalanceDto(
        UUID id,
        UUID employeeId,
        String employeeName,
        UUID leaveTypeId,
        String leaveTypeCode,
        String leaveTypeName,
        int year,
        BigDecimal openingBalance,
        BigDecimal accrued,
        BigDecimal used,
        BigDecimal pending,
        BigDecimal adjusted,
        BigDecimal available
    ) {}

    /** Manual credit (positive) or debit (negative), e.g. compensatory off (LEV "maintain leave balances"). */
    public record AdjustLeaveBalanceRequest(
        @NotNull UUID employeeId,
        @NotNull UUID leaveTypeId,
        @Min(2000) @Max(2100) int year,
        @NotNull @DecimalMin("-366.0") @DecimalMax("366.0") BigDecimal days,
        @NotBlank @Size(max = 300) String reason
    ) {}

    public record AccrualRunResultDto(LocalDate asOf, int employeesEvaluated, int balancesCreated, int creditsPosted) {}

    public record ApplyLeaveRequest(
        @NotNull UUID leaveTypeId,
        @NotNull LocalDate fromDate,
        @NotNull LocalDate toDate,
        boolean isHalfDay,
        @NotBlank @Size(max = 500) String reason,
        @Size(max = 255) String supportingDocumentName
    ) {}

    public record DecideLeaveRequest(
        boolean approve,
        @Size(max = 500) String comments
    ) {}

    public record LeaveApplicationDto(
        UUID id,
        UUID employeeId,
        String employeeCode,
        String employeeName,
        String departmentName,
        UUID leaveTypeId,
        String leaveTypeCode,
        String leaveTypeName,
        LocalDate fromDate,
        LocalDate toDate,
        BigDecimal totalDays,
        boolean isHalfDay,
        String reason,
        String supportingDocumentName,
        LeaveEnums.LeaveApplicationStatus status,
        Instant appliedAtUtc
    ) {}

    /** One decision in an application's approval chain (level 1 = manager, level 2 = HR). */
    public record LeaveApprovalDto(
        UUID id,
        int approvalLevel,
        UUID approverUserId,
        String approverName,
        LeaveEnums.LeaveApprovalDecision decision,
        String comments,
        Instant decidedAtUtc
    ) {}

    public record LeaveTransactionDto(
        UUID id,
        UUID employeeId,
        UUID leaveTypeId,
        UUID leaveApplicationId,
        LeaveEnums.LeaveTransactionType transactionType,
        BigDecimal days,
        BigDecimal balanceAfter,
        String notes,
        Instant createdAtUtc
    ) {}

    /**
     * Module API for attendance: approved leave on one day. A weekly off or holiday inside the
     * leave stays a non-working day unless the policy charged it as leave (sandwich rule).
     */
    public record LeaveDay(boolean halfDay, boolean chargesWeeklyOff, boolean chargesHoliday) {}
}
