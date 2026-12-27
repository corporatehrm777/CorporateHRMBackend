package com.hrm.api.performance.repository;

import com.hrm.api.performance.domain.ReviewCycle;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewCycleRepository extends JpaRepository<ReviewCycle, UUID> {

    Optional<ReviewCycle> findByIdAndTenantId(UUID id, UUID tenantId);

    List<ReviewCycle> findAllByTenantIdOrderByPeriodStartDesc(UUID tenantId);

    List<ReviewCycle> findAllByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);
}
