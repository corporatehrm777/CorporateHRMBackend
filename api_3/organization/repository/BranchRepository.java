package com.hrm.api.organization.repository;

import com.hrm.api.organization.domain.Branch;
import com.hrm.api.shared.persistence.IdCount;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BranchRepository extends JpaRepository<Branch, UUID> {

    List<Branch> findAllByTenantIdOrderByNameAsc(UUID tenantId);

    Optional<Branch> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndBranchCode(UUID tenantId, String branchCode);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);

    @Query("select b.tenantId as id, count(b) as total from Branch b where b.tenantId in :tenantIds group by b.tenantId")
    List<IdCount> countByTenantIds(@Param("tenantIds") Collection<UUID> tenantIds);
}
