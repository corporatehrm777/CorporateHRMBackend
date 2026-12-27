package com.hrm.api.payroll.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One month's payroll: Draft -> Calculated (repeatable) -> Approved (locked) -> Disbursed. */
@Entity
@Table(name = "payroll_runs", uniqueConstraints = @UniqueConstraint(name = "ux_payroll_runs_period", columnNames = {"tenant_id", "payroll_year", "payroll_month"}))
public class PayrollRun extends TenantScopedEntity {

    @Column(name = "payroll_year", nullable = false)
    private int year;

    @Column(name = "payroll_month", nullable = false)
    private int month;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private PayrollEnums.PayrollRunStatus status = PayrollEnums.PayrollRunStatus.Draft;

    @Column(name = "employee_count", nullable = false)
    private int employeeCount;

    @Column(name = "total_gross", nullable = false, precision = 16, scale = 2)
    private BigDecimal totalGross = BigDecimal.ZERO;

    @Column(name = "total_deductions", nullable = false, precision = 16, scale = 2)
    private BigDecimal totalDeductions = BigDecimal.ZERO;

    @Column(name = "total_net", nullable = false, precision = 16, scale = 2)
    private BigDecimal totalNet = BigDecimal.ZERO;

    @Column(name = "calculated_at_utc")
    private Instant calculatedAtUtc;

    @Column(name = "approved_by_user_id")
    private UUID approvedByUserId;

    @Column(name = "approved_at_utc")
    private Instant approvedAtUtc;

    @Column(name = "disbursed_at_utc")
    private Instant disbursedAtUtc;

    @Column(name = "payment_reference", length = 120)
    private String paymentReference;

    @Column(name = "notes", length = 500)
    private String notes = "";

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }
    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
    public PayrollEnums.PayrollRunStatus getStatus() { return status; }
    public void setStatus(PayrollEnums.PayrollRunStatus status) { this.status = status; }
    public int getEmployeeCount() { return employeeCount; }
    public void setEmployeeCount(int employeeCount) { this.employeeCount = employeeCount; }
    public BigDecimal getTotalGross() { return totalGross; }
    public void setTotalGross(BigDecimal totalGross) { this.totalGross = totalGross; }
    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public void setTotalDeductions(BigDecimal totalDeductions) { this.totalDeductions = totalDeductions; }
    public BigDecimal getTotalNet() { return totalNet; }
    public void setTotalNet(BigDecimal totalNet) { this.totalNet = totalNet; }
    public Instant getCalculatedAtUtc() { return calculatedAtUtc; }
    public void setCalculatedAtUtc(Instant calculatedAtUtc) { this.calculatedAtUtc = calculatedAtUtc; }
    public UUID getApprovedByUserId() { return approvedByUserId; }
    public void setApprovedByUserId(UUID approvedByUserId) { this.approvedByUserId = approvedByUserId; }
    public Instant getApprovedAtUtc() { return approvedAtUtc; }
    public void setApprovedAtUtc(Instant approvedAtUtc) { this.approvedAtUtc = approvedAtUtc; }
    public Instant getDisbursedAtUtc() { return disbursedAtUtc; }
    public void setDisbursedAtUtc(Instant disbursedAtUtc) { this.disbursedAtUtc = disbursedAtUtc; }
    public String getPaymentReference() { return paymentReference; }
    public void setPaymentReference(String paymentReference) { this.paymentReference = paymentReference; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
