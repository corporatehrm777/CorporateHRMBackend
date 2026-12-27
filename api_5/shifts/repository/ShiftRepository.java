package com.hrm.api.shifts.repository;

import com.hrm.api.shifts.domain.Shift;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftRepository extends JpaRepository<Shift, UUID> {
    List<Shift> findAllByTenantIdOrderByStartTimeAsc(UUID tenantId);
    boolean existsByTenantIdAndCode(UUID tenantId, String code);
    Optional<Shift> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);
}
