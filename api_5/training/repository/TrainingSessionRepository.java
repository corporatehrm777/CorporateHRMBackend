package com.hrm.api.training.repository;

import com.hrm.api.training.domain.TrainingSession;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingSessionRepository extends JpaRepository<TrainingSession, UUID> {

    Optional<TrainingSession> findByIdAndTenantId(UUID id, UUID tenantId);

    List<TrainingSession> findAllByTenantIdOrderByStartsAtUtcDesc(UUID tenantId, Pageable pageable);

    List<TrainingSession> findAllByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);
}
