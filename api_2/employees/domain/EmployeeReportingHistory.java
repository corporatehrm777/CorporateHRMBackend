package com.hrm.api.employees.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "employee_reporting_history", indexes = @Index(name = "ix_emp_reporting_history_tenant_employee", columnList = "tenant_id, employee_id, effective_from"))
public class EmployeeReportingHistory extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "previous_manager_id")
    private UUID previousManagerId;

    @Column(name = "new_manager_id")
    private UUID newManagerId;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "reason", length = 400)
    private String reason = "";

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public UUID getPreviousManagerId() { return previousManagerId; }
    public void setPreviousManagerId(UUID previousManagerId) { this.previousManagerId = previousManagerId; }
    public UUID getNewManagerId() { return newManagerId; }
    public void setNewManagerId(UUID newManagerId) { this.newManagerId = newManagerId; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
