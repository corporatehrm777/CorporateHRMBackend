package com.hrm.api.shifts.repository;

import com.hrm.api.shifts.domain.ShiftPolicy;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftPolicyRepository extends JpaRepository<ShiftPolicy, UUID> {
    List<ShiftPolicy> findAllByTenantIdOrderByIsDefaultDescNameAsc(UUID tenantId);
    Optional<ShiftPolicy> findFirstByTenantIdAndIsDefaultTrue(UUID tenantId);
    Optional<ShiftPolicy> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);
}
