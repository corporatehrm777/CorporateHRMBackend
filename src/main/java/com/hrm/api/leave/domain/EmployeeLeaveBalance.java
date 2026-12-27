package com.hrm.api.leave.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "employee_leave_balances",
    uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "employee_id", "leave_type_id", "leave_year"}),
    indexes = @Index(name = "ix_leave_balances_tenant_year", columnList = "tenant_id, leave_year"))
public class EmployeeLeaveBalance extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "leave_type_id", nullable = false)
    private UUID leaveTypeId;

    @Column(name = "leave_year", nullable = false)
    private int year;

    @Column(name = "opening_balance", nullable = false, precision = 6, scale = 2)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Column(name = "accrued", nullable = false, precision = 6, scale = 2)
    private BigDecimal accrued = BigDecimal.ZERO;

    @Column(name = "used", nullable = false, precision = 6, scale = 2)
    private BigDecimal used = BigDecimal.ZERO;

    @Column(name = "pending", nullable = false, precision = 6, scale = 2)
    private BigDecimal pending = BigDecimal.ZERO;

    @Column(name = "adjusted", nullable = false, precision = 6, scale = 2)
    private BigDecimal adjusted = BigDecimal.ZERO;

    public BigDecimal getAvailable() {
        return openingBalance.add(accrued).add(adjusted).subtract(used).subtract(pending);
    }

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(UUID leaveTypeId) { this.leaveTypeId = leaveTypeId; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public BigDecimal getOpeningBalance() { return openingBalance; }
    public void setOpeningBalance(BigDecimal openingBalance) { this.openingBalance = openingBalance; }
    public BigDecimal getAccrued() { return accrued; }
    public void setAccrued(BigDecimal accrued) { this.accrued = accrued; }
    public BigDecimal getUsed() { return used; }
    public void setUsed(BigDecimal used) { this.used = used; }
    public BigDecimal getPending() { return pending; }
    public void setPending(BigDecimal pending) { this.pending = pending; }
    public BigDecimal getAdjusted() { return adjusted; }
    public void setAdjusted(BigDecimal adjusted) { this.adjusted = adjusted; }
}
