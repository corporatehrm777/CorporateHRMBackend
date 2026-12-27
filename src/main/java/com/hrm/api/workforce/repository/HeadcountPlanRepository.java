package com.hrm.api.workforce.repository;

import com.hrm.api.workforce.domain.HeadcountPlan;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HeadcountPlanRepository extends JpaRepository<HeadcountPlan, UUID> {

    Optional<HeadcountPlan> findByIdAndTenantId(UUID id, UUID tenantId);

    List<HeadcountPlan> findAllByTenantIdAndPlanYearOrderByDepartmentIdAsc(UUID tenantId, int planYear);
}
