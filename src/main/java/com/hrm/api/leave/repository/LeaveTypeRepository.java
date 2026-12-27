package com.hrm.api.leave.repository;

import com.hrm.api.leave.domain.LeaveType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeaveTypeRepository extends JpaRepository<LeaveType, UUID> {
    List<LeaveType> findAllByTenantIdOrderByNameAsc(UUID tenantId);
    boolean existsByTenantIdAndCode(UUID tenantId, String code);

    Optional<LeaveType> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<LeaveType> findByTenantIdAndCode(UUID tenantId, String code);
}
