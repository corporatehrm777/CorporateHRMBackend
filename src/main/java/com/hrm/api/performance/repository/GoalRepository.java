package com.hrm.api.performance.repository;

import com.hrm.api.performance.domain.Goal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GoalRepository extends JpaRepository<Goal, UUID> {

    Optional<Goal> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Goal> findAllByTenantIdOrderByCreatedAtUtcDesc(UUID tenantId, Pageable pageable);

    List<Goal> findAllByTenantIdAndEmployeeIdInOrderByCreatedAtUtcDesc(UUID tenantId, Collection<UUID> employeeIds, Pageable pageable);

    List<Goal> findAllByTenantIdAndEmployeeIdAndReviewCycleId(UUID tenantId, UUID employeeId, UUID reviewCycleId);
}
