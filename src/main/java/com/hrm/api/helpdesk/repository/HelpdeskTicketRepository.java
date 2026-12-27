package com.hrm.api.helpdesk.repository;

import com.hrm.api.helpdesk.domain.HelpdeskTicket;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface HelpdeskTicketRepository extends JpaRepository<HelpdeskTicket, UUID> {

    Optional<HelpdeskTicket> findByIdAndTenantId(UUID id, UUID tenantId);

    List<HelpdeskTicket> findAllByTenantIdOrderByCreatedAtUtcDesc(UUID tenantId, Pageable pageable);

    List<HelpdeskTicket> findAllByTenantIdAndRequesterEmployeeIdOrderByCreatedAtUtcDesc(UUID tenantId, UUID requesterEmployeeId, Pageable pageable);

    @Query("select coalesce(max(t.ticketNumber), 0) from HelpdeskTicket t where t.tenantId = :tenantId")
    long maxTicketNumber(@Param("tenantId") UUID tenantId);
}
