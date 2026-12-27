package com.hrm.api.shifts.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "employee_shift_assignments", indexes = {
    @Index(name = "ix_emp_shift_tenant_emp_active", columnList = "tenant_id, employee_id, is_active"),
    @Index(name = "ix_emp_shift_tenant_from", columnList = "tenant_id, effective_from")
})
public class EmployeeShiftAssignment extends ShiftAssignmentBase {

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }

    @Override
    public UUID getTargetId() {
        return employeeId;
    }

    @Override
    public void setTargetId(UUID targetId) {
        this.employeeId = targetId;
    }
}
