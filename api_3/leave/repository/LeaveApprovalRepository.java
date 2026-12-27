package com.hrm.api.leave.repository;

import com.hrm.api.leave.domain.LeaveApproval;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveApprovalRepository extends JpaRepository<LeaveApproval, UUID> {
    List<LeaveApproval> findByTenantIdAndLeaveApplicationIdOrderByDecidedAtUtcAsc(UUID tenantId, UUID leaveApplicationId);
}
