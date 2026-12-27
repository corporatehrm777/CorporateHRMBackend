package com.hrm.api.shifts.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "department_shift_assignments", indexes = {
    @Index(name = "ix_dept_shift_tenant_dept_active", columnList = "tenant_id, department_id, is_active"),
    @Index(name = "ix_dept_shift_tenant_from", columnList = "tenant_id, effective_from")
})
public class DepartmentShiftAssignment extends ShiftAssignmentBase {

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    public UUID getDepartmentId() { return departmentId; }
    public void setDepartmentId(UUID departmentId) { this.departmentId = departmentId; }

    @Override
    public UUID getTargetId() {
        return departmentId;
    }

    @Override
    public void setTargetId(UUID targetId) {
        this.departmentId = targetId;
    }
}
