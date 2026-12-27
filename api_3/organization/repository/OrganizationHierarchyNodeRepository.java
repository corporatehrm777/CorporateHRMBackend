package com.hrm.api.organization.repository;

import com.hrm.api.organization.domain.OrganizationHierarchyNode;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationHierarchyNodeRepository extends JpaRepository<OrganizationHierarchyNode, UUID> {

    List<OrganizationHierarchyNode> findAllByTenantId(UUID tenantId);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);
}
