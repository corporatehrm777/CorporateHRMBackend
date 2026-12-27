package com.hrm.api.assets.repository;

import com.hrm.api.assets.domain.AssetAssignment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetAssignmentRepository extends JpaRepository<AssetAssignment, UUID> {

    List<AssetAssignment> findAllByTenantIdAndAssetIdOrderByAssignedOnDesc(UUID tenantId, UUID assetId);

    List<AssetAssignment> findAllByTenantIdAndReturnedOnIsNull(UUID tenantId);

    List<AssetAssignment> findAllByTenantIdAndEmployeeIdAndReturnedOnIsNull(UUID tenantId, UUID employeeId);

    Optional<AssetAssignment> findFirstByTenantIdAndAssetIdAndReturnedOnIsNull(UUID tenantId, UUID assetId);
}
