package com.hrm.api.employees.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "employee_status_history", indexes = @Index(name = "ix_emp_status_history_tenant_employee", columnList = "tenant_id, employee_id, effective_from"))
public class EmployeeStatusHistory extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", nullable = false, length = 32)
    private EmployeeEnums.EmploymentStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 32)
    private EmployeeEnums.EmploymentStatus newStatus;

    @Column(name = "previous_branch_id")
    private UUID previousBranchId;

    @Column(name = "new_branch_id")
    private UUID newBranchId;

    @Column(name = "previous_department_id")
    private UUID previousDepartmentId;

    @Column(name = "new_department_id")
    private UUID newDepartmentId;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "reason", length = 400)
    private String reason = "";

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public EmployeeEnums.EmploymentStatus getPreviousStatus() { return previousStatus; }
    public void setPreviousStatus(EmployeeEnums.EmploymentStatus previousStatus) { this.previousStatus = previousStatus; }
    public EmployeeEnums.EmploymentStatus getNewStatus() { return newStatus; }
    public void setNewStatus(EmployeeEnums.EmploymentStatus newStatus) { this.newStatus = newStatus; }
    public UUID getPreviousBranchId() { return previousBranchId; }
    public void setPreviousBranchId(UUID previousBranchId) { this.previousBranchId = previousBranchId; }
    public UUID getNewBranchId() { return newBranchId; }
    public void setNewBranchId(UUID newBranchId) { this.newBranchId = newBranchId; }
    public UUID getPreviousDepartmentId() { return previousDepartmentId; }
    public void setPreviousDepartmentId(UUID previousDepartmentId) { this.previousDepartmentId = previousDepartmentId; }
    public UUID getNewDepartmentId() { return newDepartmentId; }
    public void setNewDepartmentId(UUID newDepartmentId) { this.newDepartmentId = newDepartmentId; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
