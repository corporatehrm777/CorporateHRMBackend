package com.hrm.api.leave.domain;

import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "leave_policies", indexes = @Index(name = "ix_leave_policies_tenant_type", columnList = "tenant_id, leave_type_id"))
public class LeavePolicy extends TenantScopedEntity {

    @Column(name = "leave_type_id", nullable = false)
    private UUID leaveTypeId;

    @Column(name = "name", nullable = false, length = 150)
    private String name = "";

    @Column(name = "annual_entitlement", nullable = false, precision = 5, scale = 2)
    private BigDecimal annualEntitlement = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "accrual_frequency", nullable = false, length = 24)
    private LeaveEnums.LeaveAccrualFrequency accrualFrequency = LeaveEnums.LeaveAccrualFrequency.Annual;

    @Column(name = "max_carry_forward", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxCarryForward = BigDecimal.ZERO;

    @Column(name = "allow_half_day", nullable = false)
    private boolean allowHalfDay = true;

    @Column(name = "allow_negative_balance", nullable = false)
    private boolean allowNegativeBalance;

    @Column(name = "allow_cancellation_after_approval", nullable = false)
    private boolean allowCancellationAfterApproval = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_levels", length = 24)
    private LeaveEnums.LeaveApprovalLevels approvalLevels;

    @Column(name = "min_notice_days", nullable = false)
    private int minNoticeDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "applicable_employment_type", length = 24)
    private EmployeeEnums.EmploymentType applicableEmploymentType;

    @Column(name = "require_confirmed_probation", nullable = false)
    private boolean requireConfirmedProbation;

    /** Sandwich rule: whether weekly offs inside a leave period are charged as leave days. */
    @Column(name = "count_weekly_offs_as_leave", nullable = false)
    private boolean countWeeklyOffsAsLeave;

    /** Whether holidays inside a leave period are charged as leave days. */
    @Column(name = "count_holidays_as_leave", nullable = false)
    private boolean countHolidaysAsLeave;

    public UUID getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(UUID leaveTypeId) { this.leaveTypeId = leaveTypeId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getAnnualEntitlement() { return annualEntitlement; }
    public void setAnnualEntitlement(BigDecimal annualEntitlement) { this.annualEntitlement = annualEntitlement; }
    public LeaveEnums.LeaveAccrualFrequency getAccrualFrequency() { return accrualFrequency; }
    public void setAccrualFrequency(LeaveEnums.LeaveAccrualFrequency accrualFrequency) { this.accrualFrequency = accrualFrequency; }
    public BigDecimal getMaxCarryForward() { return maxCarryForward; }
    public void setMaxCarryForward(BigDecimal maxCarryForward) { this.maxCarryForward = maxCarryForward; }
    public boolean isAllowHalfDay() { return allowHalfDay; }
    public void setAllowHalfDay(boolean allowHalfDay) { this.allowHalfDay = allowHalfDay; }
    public boolean isAllowNegativeBalance() { return allowNegativeBalance; }
    public void setAllowNegativeBalance(boolean allowNegativeBalance) { this.allowNegativeBalance = allowNegativeBalance; }
    public boolean isAllowCancellationAfterApproval() { return allowCancellationAfterApproval; }
    public void setAllowCancellationAfterApproval(boolean allowCancellationAfterApproval) { this.allowCancellationAfterApproval = allowCancellationAfterApproval; }
    public LeaveEnums.LeaveApprovalLevels getApprovalLevels() { return approvalLevels; }
    public void setApprovalLevels(LeaveEnums.LeaveApprovalLevels approvalLevels) { this.approvalLevels = approvalLevels; }
    public int getMinNoticeDays() { return minNoticeDays; }
    public void setMinNoticeDays(int minNoticeDays) { this.minNoticeDays = minNoticeDays; }
    public EmployeeEnums.EmploymentType getApplicableEmploymentType() { return applicableEmploymentType; }
    public void setApplicableEmploymentType(EmployeeEnums.EmploymentType applicableEmploymentType) { this.applicableEmploymentType = applicableEmploymentType; }
    public boolean isRequireConfirmedProbation() { return requireConfirmedProbation; }
    public void setRequireConfirmedProbation(boolean requireConfirmedProbation) { this.requireConfirmedProbation = requireConfirmedProbation; }

    public boolean isCountWeeklyOffsAsLeave() { return countWeeklyOffsAsLeave; }
    public void setCountWeeklyOffsAsLeave(boolean value) { this.countWeeklyOffsAsLeave = value; }
    public boolean isCountHolidaysAsLeave() { return countHolidaysAsLeave; }
    public void setCountHolidaysAsLeave(boolean value) { this.countHolidaysAsLeave = value; }
}
