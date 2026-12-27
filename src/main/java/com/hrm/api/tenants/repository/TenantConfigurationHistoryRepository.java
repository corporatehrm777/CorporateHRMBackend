package com.hrm.api.tenants.repository;

import com.hrm.api.tenants.domain.TenantConfigurationHistory;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantConfigurationHistoryRepository extends JpaRepository<TenantConfigurationHistory, UUID> {
    List<TenantConfigurationHistory> findByTenantIdOrderByCreatedAtUtcDesc(UUID tenantId, Pageable pageable);
}
