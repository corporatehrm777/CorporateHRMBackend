package com.hrm.api.shared.audit;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    Page<AuditLog> findAllByOrderByTimestampUtcDesc(Pageable pageable);
    Page<AuditLog> findAllByEntityNameOrderByTimestampUtcDesc(String entityName, Pageable pageable);
    Page<AuditLog> findAllByTenantIdOrderByTimestampUtcDesc(UUID tenantId, Pageable pageable);
    Page<AuditLog> findAllByTenantIdAndEntityNameOrderByTimestampUtcDesc(UUID tenantId, String entityName, Pageable pageable);
}
