package com.hrm.api.shifts.repository;

import com.hrm.api.shifts.domain.EmployeeShiftAssignment;
import java.util.List;
import java.util.UUID;

public interface EmployeeShiftAssignmentRepository extends ShiftAssignmentRepository<EmployeeShiftAssignment> {

    List<EmployeeShiftAssignment> findAllByTenantIdAndEmployeeIdAndIsActiveTrue(UUID tenantId, UUID employeeId);
}
