package com.hrm.api.assistant.repository;

import com.hrm.api.assistant.domain.AssistantExchange;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssistantExchangeRepository extends JpaRepository<AssistantExchange, UUID> {

    List<AssistantExchange> findAllByTenantIdAndUserIdOrderByAskedAtUtcDesc(UUID tenantId, UUID userId, Pageable pageable);
}
