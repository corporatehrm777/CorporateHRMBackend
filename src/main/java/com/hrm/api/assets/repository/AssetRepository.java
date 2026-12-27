package com.hrm.api.assets.repository;

import com.hrm.api.assets.domain.Asset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetRepository extends JpaRepository<Asset, UUID> {

    Optional<Asset> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Asset> findAllByTenantIdOrderByAssetTagAsc(UUID tenantId);

    List<Asset> findAllByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);

    boolean existsByTenantIdAndAssetTagIgnoreCaseAndIdNot(UUID tenantId, String assetTag, UUID id);
}
