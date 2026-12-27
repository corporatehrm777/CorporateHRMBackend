package com.hrm.api.leave.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "leave_applications", indexes = {
    @Index(name = "ix_leave_apps_tenant_emp_status_dates", columnList = "tenant_id, employee_id, status, from_date, to_date"),
    @Index(name = "ix_leave_apps_tenant_applied", columnList = "tenant_id, applied_at_utc"),
    @Index(name = "ix_leave_apps_tenant_status", columnList = "tenant_id, status"),
    @Index(name = "ix_leave_apps_tenant_dates", columnList = "tenant_id, from_date, to_date")
})
public class LeaveApplication extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "leave_type_id", nullable = false)
    private UUID leaveTypeId;

    @Column(name = "from_date", nullable = false)
    private LocalDate fromDate;

    @Column(name = "to_date", nullable = false)
    private LocalDate toDate;

    @Column(name = "total_days", nullable = false, precision = 5, scale = 2)
    private BigDecimal totalDays = BigDecimal.ONE;

    @Column(name = "is_half_day", nullable = false)
    private boolean isHalfDay;

    /** Snapshot of the policy's sandwich rules when the leave was applied. */
    @Column(name = "counts_weekly_offs", nullable = false)
    private boolean countsWeeklyOffs;

    @Column(name = "counts_holidays", nullable = false)
    private boolean countsHolidays;

    @Column(name = "reason", nullable = false, length = 600)
    private String reason = "";

    @Column(name = "supporting_document_name", length = 260)
    private String supportingDocumentName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private LeaveEnums.LeaveApplicationStatus status = LeaveEnums.LeaveApplicationStatus.PendingManager;

    @Column(name = "applied_at_utc", nullable = false)
    private Instant appliedAtUtc = Instant.now();

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getLeaveTypeId() { return leaveTypeId; }
    public void setLeaveTypeId(UUID leaveTypeId) { this.leaveTypeId = leaveTypeId; }
    public LocalDate getFromDate() { return fromDate; }
    public void setFromDate(LocalDate fromDate) { this.fromDate = fromDate; }
    public LocalDate getToDate() { return toDate; }
    public void setToDate(LocalDate toDate) { this.toDate = toDate; }
    public BigDecimal getTotalDays() { return totalDays; }
    public void setTotalDays(BigDecimal totalDays) { this.totalDays = totalDays; }
    public boolean isHalfDay() { return isHalfDay; }
    public void setHalfDay(boolean halfDay) { isHalfDay = halfDay; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getSupportingDocumentName() { return supportingDocumentName; }
    public void setSupportingDocumentName(String supportingDocumentName) { this.supportingDocumentName = supportingDocumentName; }
    public LeaveEnums.LeaveApplicationStatus getStatus() { return status; }
    public void setStatus(LeaveEnums.LeaveApplicationStatus status) { this.status = status; }
    public Instant getAppliedAtUtc() { return appliedAtUtc; }
    public void setAppliedAtUtc(Instant appliedAtUtc) { this.appliedAtUtc = appliedAtUtc; }

    public boolean isCountsWeeklyOffs() { return countsWeeklyOffs; }
    public void setCountsWeeklyOffs(boolean value) { this.countsWeeklyOffs = value; }
    public boolean isCountsHolidays() { return countsHolidays; }
    public void setCountsHolidays(boolean value) { this.countsHolidays = value; }
}
