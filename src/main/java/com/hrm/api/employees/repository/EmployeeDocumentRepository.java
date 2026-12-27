package com.hrm.api.employees.repository;

import com.hrm.api.employees.domain.EmployeeDocument;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, UUID> {
    Optional<EmployeeDocument> findByIdAndTenantIdAndEmployeeId(UUID id, UUID tenantId, UUID employeeId);

    List<EmployeeDocument> findAllByTenantIdAndEmployeeIdAndIsCurrentTrueAndArchivedAtUtcIsNullOrderByUploadedAtUtcDesc(UUID tenantId, UUID employeeId);

    List<EmployeeDocument> findAllByTenantIdAndEmployeeIdAndDocumentGroupIdOrderByVersionDesc(UUID tenantId, UUID employeeId, UUID documentGroupId);
}
