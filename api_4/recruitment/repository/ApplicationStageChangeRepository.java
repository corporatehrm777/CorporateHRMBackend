package com.hrm.api.recruitment.repository;

import com.hrm.api.recruitment.domain.ApplicationStageChange;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationStageChangeRepository extends JpaRepository<ApplicationStageChange, UUID> {

    List<ApplicationStageChange> findAllByTenantIdAndJobApplicationIdOrderByChangedAtUtcAsc(UUID tenantId, UUID jobApplicationId);
}
