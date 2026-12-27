package com.hrm.api.performance.repository;

import com.hrm.api.performance.domain.PerformanceReview;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PerformanceReviewRepository extends JpaRepository<PerformanceReview, UUID> {

    Optional<PerformanceReview> findByIdAndTenantId(UUID id, UUID tenantId);

    List<PerformanceReview> findAllByTenantIdAndReviewCycleId(UUID tenantId, UUID reviewCycleId);

    List<PerformanceReview> findAllByTenantIdAndEmployeeIdIn(UUID tenantId, Collection<UUID> employeeIds);

    List<PerformanceReview> findAllByTenantIdAndReviewerEmployeeId(UUID tenantId, UUID reviewerEmployeeId);
}
