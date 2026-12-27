package com.hrm.api.leave.domain;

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
@Table(name = "leave_transactions", indexes = {
    @Index(name = "ix_leave_tx_tenant_emp_created", columnList = "tenant_id, employee_id, created_at_utc"),
    @Index(name = "ix_leave_tx_tenant_created", columnList = "tenant_id, created_at_utc"),
    @Index(name = "ix_leave_tx_tenant_emp_type_period", columnList = "tenant_id, employee_id, leave_type_id, accrual_period")
})
public class LeaveTransaction extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "leave_type_id", nullable = false)
    private UUID leaveTypeId;

    @Column(name = "leave_application_id")
    private UUID leaveApplicationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 32)
    private LeaveEnums.LeaveTransactionType transactionType;

    @Column(name = "days", nullable = false, precision = 6, scale = 2)
    private BigDecimal days = BigDecimal.ZERO;

    @Column(name = "balance_after", nullable = false, precision = 6, scale = 2)
    private BigDecimal balanceAfter = BigDecimal.ZERO;

    @Column(name = "notes", length = 400)
    private String notes = "";

    /** "2026" for annual credits, "2026-04" for monthly credits; makes accrual idempotent. */
    @Column(name = "accrual_period", length = 7)
    private String accrualPeriod;

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(UUID leaveTypeId) { this.leaveTypeId = leaveTypeId; }
    public UUID getLeaveApplicationId() { return leaveApplicationId; }
    public void setLeaveApplicationId(UUID leaveApplicationId) { this.leaveApplicationId = leaveApplicationId; }
    public LeaveEnums.LeaveTransactionType getTransactionType() { return transactionType; }
    public void setTransactionType(LeaveEnums.LeaveTransactionType transactionType) { this.transactionType = transactionType; }
    public BigDecimal getDays() { return days; }
    public void setDays(BigDecimal days) { this.days = days; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public void setBalanceAfter(BigDecimal balanceAfter) { this.balanceAfter = balanceAfter; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getAccrualPeriod() { return accrualPeriod; }
    public void setAccrualPeriod(String accrualPeriod) { this.accrualPeriod = accrualPeriod; }
}
