package com.hrm.api.shifts.repository;

import com.hrm.api.shifts.domain.ShiftRotation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftRotationRepository extends JpaRepository<ShiftRotation, UUID> {

    List<ShiftRotation> findAllByTenantIdOrderByNameAsc(UUID tenantId);

    Optional<ShiftRotation> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<ShiftRotation> findByTenantIdAndCode(UUID tenantId, String code);
}
