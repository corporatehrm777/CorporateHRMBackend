package com.hrm.api.shifts.repository;

import com.hrm.api.shifts.domain.ShiftEnums;
import com.hrm.api.shifts.domain.WeeklyOffConfiguration;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WeeklyOffConfigurationRepository extends JpaRepository<WeeklyOffConfiguration, UUID> {
    List<WeeklyOffConfiguration> findAllByTenantId(UUID tenantId);
    Optional<WeeklyOffConfiguration> findByTenantIdAndScopeLevelAndScopeEntityId(
        UUID tenantId, ShiftEnums.ShiftAssignmentLevel scopeLevel, UUID scopeEntityId);
}
