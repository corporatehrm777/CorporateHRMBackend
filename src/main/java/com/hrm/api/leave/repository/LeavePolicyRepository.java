package com.hrm.api.leave.repository;

import com.hrm.api.leave.domain.LeavePolicy;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeavePolicyRepository extends JpaRepository<LeavePolicy, UUID> {
    List<LeavePolicy> findAllByTenantIdOrderByNameAsc(UUID tenantId);
    List<LeavePolicy> findAllByTenantIdAndLeaveTypeId(UUID tenantId, UUID leaveTypeId);

    java.util.Optional<LeavePolicy> findByIdAndTenantId(UUID id, UUID tenantId);
}
