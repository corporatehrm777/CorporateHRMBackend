package com.hrm.api.shifts.repository;

import com.hrm.api.shifts.domain.ShiftAssignmentBase;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

/** Queries shared by the four assignment-level repositories. */
@NoRepositoryBean
public interface ShiftAssignmentRepository<A extends ShiftAssignmentBase> extends JpaRepository<A, UUID> {

    List<A> findAllByTenantIdOrderByEffectiveFromDesc(UUID tenantId);

    List<A> findAllByTenantIdAndIsActiveTrue(UUID tenantId);

    Optional<A> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndRotationIdAndIsActiveTrue(UUID tenantId, UUID rotationId);

    boolean existsByTenantIdAndShiftIdAndIsActiveTrue(UUID tenantId, UUID shiftId);
}
