package com.hrm.api.tenants.repository;

import com.hrm.api.tenants.domain.Tenant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {


    boolean existsByTenantCode(String tenantCode);

    List<Tenant> findAllByOrderByCompanyNameAsc();

    @Query("select t.id from Tenant t where t.isActive = true")
    List<UUID> findActiveIds();
}
