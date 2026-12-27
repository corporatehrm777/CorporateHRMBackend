package com.hrm.api.communications.repository;

import com.hrm.api.communications.domain.CompanyEvent;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyEventRepository extends JpaRepository<CompanyEvent, UUID> {

    java.util.Optional<CompanyEvent> findByIdAndTenantId(UUID id, UUID tenantId);
    List<CompanyEvent> findByTenantIdOrderByEventDateAsc(UUID tenantId);
}
