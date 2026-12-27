package com.hrm.api.helpdesk.repository;

import com.hrm.api.helpdesk.domain.HelpdeskComment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HelpdeskCommentRepository extends JpaRepository<HelpdeskComment, UUID> {

    List<HelpdeskComment> findAllByTenantIdAndHelpdeskTicketIdOrderByPostedAtUtcAsc(UUID tenantId, UUID helpdeskTicketId);
}
