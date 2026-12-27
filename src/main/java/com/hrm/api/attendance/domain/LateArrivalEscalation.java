package com.hrm.api.attendance.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/** Records that an employee's monthly late-arrival limit was exceeded, so escalation happens once per month (SRS 5.4). */
@Entity
@Table(name = "late_arrival_escalations",
    uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "employee_id", "year_month"}))
public class LateArrivalEscalation extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "year_month", nullable = false, length = 7)
    private String yearMonth;

    @Column(name = "late_count", nullable = false)
    private int lateCount;

    @Column(name = "monthly_limit", nullable = false)
    private int monthlyLimit;

    @Column(name = "escalated_at_utc", nullable = false)
    private Instant escalatedAtUtc;

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public String getYearMonth() { return yearMonth; }
    public void setYearMonth(String yearMonth) { this.yearMonth = yearMonth; }
    public int getLateCount() { return lateCount; }
    public void setLateCount(int lateCount) { this.lateCount = lateCount; }
    public int getMonthlyLimit() { return monthlyLimit; }
    public void setMonthlyLimit(int monthlyLimit) { this.monthlyLimit = monthlyLimit; }
    public Instant getEscalatedAtUtc() { return escalatedAtUtc; }
    public void setEscalatedAtUtc(Instant escalatedAtUtc) { this.escalatedAtUtc = escalatedAtUtc; }
}
