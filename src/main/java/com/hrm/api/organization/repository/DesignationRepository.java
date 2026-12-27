package com.hrm.api.organization.repository;

import com.hrm.api.organization.domain.Designation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DesignationRepository extends JpaRepository<Designation, UUID> {

    List<Designation> findAllByTenantIdOrderByLevelAscTitleAsc(UUID tenantId);

    boolean existsByTenantIdAndCode(UUID tenantId, String code);

    Optional<Designation> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Designation> findByTenantIdAndCode(UUID tenantId, String code);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);
}
