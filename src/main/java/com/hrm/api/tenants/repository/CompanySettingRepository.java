package com.hrm.api.tenants.repository;

import com.hrm.api.tenants.domain.CompanySetting;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanySettingRepository extends JpaRepository<CompanySetting, UUID> {
    Optional<CompanySetting> findByTenantId(UUID tenantId);
}
