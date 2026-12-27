package com.hrm.api.assets.repository;

import com.hrm.api.assets.domain.AssetCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetCategoryRepository extends JpaRepository<AssetCategory, UUID> {

    Optional<AssetCategory> findByIdAndTenantId(UUID id, UUID tenantId);

    List<AssetCategory> findAllByTenantIdOrderByNameAsc(UUID tenantId);

    boolean existsByTenantIdAndCodeIgnoreCaseAndIdNot(UUID tenantId, String code, UUID id);
}
