package com.hrm.api.organization.repository;

import com.hrm.api.organization.domain.Department;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    List<Department> findAllByTenantIdOrderByNameAsc(UUID tenantId);

    Optional<Department> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndCode(UUID tenantId, String code);

    Optional<Department> findByTenantIdAndCode(UUID tenantId, String code);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);
}
