package com.hrm.api.shifts.repository;

import com.hrm.api.shifts.domain.DepartmentShiftAssignment;
import java.util.List;
import java.util.UUID;

public interface DepartmentShiftAssignmentRepository extends ShiftAssignmentRepository<DepartmentShiftAssignment> {

    List<DepartmentShiftAssignment> findAllByTenantIdAndDepartmentIdAndIsActiveTrue(UUID tenantId, UUID departmentId);
}
