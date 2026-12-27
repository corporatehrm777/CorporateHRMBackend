package com.hrm.api.shifts.repository;

import com.hrm.api.shifts.domain.BranchShiftAssignment;
import java.util.List;
import java.util.UUID;

public interface BranchShiftAssignmentRepository extends ShiftAssignmentRepository<BranchShiftAssignment> {

    List<BranchShiftAssignment> findAllByTenantIdAndBranchIdAndIsActiveTrue(UUID tenantId, UUID branchId);
}
