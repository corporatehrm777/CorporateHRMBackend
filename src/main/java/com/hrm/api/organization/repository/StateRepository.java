package com.hrm.api.organization.repository;

import com.hrm.api.organization.domain.State;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StateRepository extends JpaRepository<State, UUID> {

    List<State> findAllByTenantIdOrderByNameAsc(UUID tenantId);

    boolean existsByTenantIdAndCode(UUID tenantId, String code);

    Optional<State> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<State> findByTenantIdAndCode(UUID tenantId, String code);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);
}
