package com.hrm.api.payroll.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Effective-dated salary of an employee; the latest row on or before a payroll period end applies. */
@Entity
@Table(name = "employee_salary_details",
    uniqueConstraints = @UniqueConstraint(name = "ux_employee_salary_effective", columnNames = {"tenant_id", "employee_id", "effective_from"}),
    indexes = @Index(name = "ix_employee_salary_employee", columnList = "tenant_id, employee_id, effective_from"))
public class EmployeeSalaryDetail extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "salary_structure_id", nullable = false)
    private UUID salaryStructureId;

    @Column(name = "annual_ctc", nullable = false, precision = 14, scale = 2)
    private BigDecimal annualCtc = BigDecimal.ZERO;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "notes", length = 400)
    private String notes = "";

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getSalaryStructureId() { return salaryStructureId; }
    public void setSalaryStructureId(UUID salaryStructureId) { this.salaryStructureId = salaryStructureId; }
    public BigDecimal getAnnualCtc() { return annualCtc; }
    public void setAnnualCtc(BigDecimal annualCtc) { this.annualCtc = annualCtc; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
