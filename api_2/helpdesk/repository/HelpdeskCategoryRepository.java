package com.hrm.api.helpdesk.repository;

import com.hrm.api.helpdesk.domain.HelpdeskCategory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HelpdeskCategoryRepository extends JpaRepository<HelpdeskCategory, UUID> {

    Optional<HelpdeskCategory> findByIdAndTenantId(UUID id, UUID tenantId);

    List<HelpdeskCategory> findAllByTenantIdOrderByNameAsc(UUID tenantId);

    boolean existsByTenantIdAndCodeIgnoreCaseAndIdNot(UUID tenantId, String code, UUID id);
}
