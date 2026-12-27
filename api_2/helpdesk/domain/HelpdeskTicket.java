package com.hrm.api.helpdesk.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "helpdesk_tickets",
    uniqueConstraints = @UniqueConstraint(name = "ux_helpdesk_tickets_number", columnNames = {"tenant_id", "ticket_number"}),
    indexes = {
        @Index(name = "ix_helpdesk_tickets_requester", columnList = "tenant_id, requester_employee_id"),
        @Index(name = "ix_helpdesk_tickets_status", columnList = "tenant_id, status, due_at_utc")
    })
public class HelpdeskTicket extends TenantScopedEntity {

    @Column(name = "ticket_number", nullable = false)
    private long ticketNumber;

    @Column(name = "requester_employee_id", nullable = false)
    private UUID requesterEmployeeId;

    @Column(name = "helpdesk_category_id", nullable = false)
    private UUID helpdeskCategoryId;

    @Column(name = "subject", nullable = false, length = 200)
    private String subject = "";

    @Column(name = "description", nullable = false, length = 4000)
    private String description = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 24)
    private HelpdeskEnums.TicketPriority priority = HelpdeskEnums.TicketPriority.Medium;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private HelpdeskEnums.TicketStatus status = HelpdeskEnums.TicketStatus.Open;

    @Column(name = "assignee_user_id")
    private UUID assigneeUserId;

    @Column(name = "due_at_utc", nullable = false)
    private Instant dueAtUtc;

    @Column(name = "resolved_at_utc")
    private Instant resolvedAtUtc;

    public long getTicketNumber() { return ticketNumber; }
    public void setTicketNumber(long ticketNumber) { this.ticketNumber = ticketNumber; }
    public UUID getRequesterEmployeeId() { return requesterEmployeeId; }
    public void setRequesterEmployeeId(UUID requesterEmployeeId) { this.requesterEmployeeId = requesterEmployeeId; }
    public UUID getHelpdeskCategoryId() { return helpdeskCategoryId; }
    public void setHelpdeskCategoryId(UUID helpdeskCategoryId) { this.helpdeskCategoryId = helpdeskCategoryId; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public HelpdeskEnums.TicketPriority getPriority() { return priority; }
    public void setPriority(HelpdeskEnums.TicketPriority priority) { this.priority = priority; }
    public HelpdeskEnums.TicketStatus getStatus() { return status; }
    public void setStatus(HelpdeskEnums.TicketStatus status) { this.status = status; }
    public UUID getAssigneeUserId() { return assigneeUserId; }
    public void setAssigneeUserId(UUID assigneeUserId) { this.assigneeUserId = assigneeUserId; }
    public Instant getDueAtUtc() { return dueAtUtc; }
    public void setDueAtUtc(Instant dueAtUtc) { this.dueAtUtc = dueAtUtc; }
    public Instant getResolvedAtUtc() { return resolvedAtUtc; }
    public void setResolvedAtUtc(Instant resolvedAtUtc) { this.resolvedAtUtc = resolvedAtUtc; }
}
