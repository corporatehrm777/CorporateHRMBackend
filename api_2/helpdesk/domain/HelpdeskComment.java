package com.hrm.api.helpdesk.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Conversation entry; internal notes are visible to helpdesk agents only. */
@Entity
@Table(name = "helpdesk_comments", indexes = @Index(name = "ix_helpdesk_comments_ticket", columnList = "tenant_id, helpdesk_ticket_id, posted_at_utc"))
public class HelpdeskComment extends TenantScopedEntity {

    @Column(name = "helpdesk_ticket_id", nullable = false)
    private UUID helpdeskTicketId;

    @Column(name = "author_user_id")
    private UUID authorUserId;

    @Column(name = "body", nullable = false, length = 4000)
    private String body = "";

    @Column(name = "is_internal", nullable = false)
    private boolean isInternal;

    @Column(name = "posted_at_utc", nullable = false)
    private Instant postedAtUtc;

    public UUID getHelpdeskTicketId() { return helpdeskTicketId; }
    public void setHelpdeskTicketId(UUID helpdeskTicketId) { this.helpdeskTicketId = helpdeskTicketId; }
    public UUID getAuthorUserId() { return authorUserId; }
    public void setAuthorUserId(UUID authorUserId) { this.authorUserId = authorUserId; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public boolean isInternal() { return isInternal; }
    public void setInternal(boolean internal) { isInternal = internal; }
    public Instant getPostedAtUtc() { return postedAtUtc; }
    public void setPostedAtUtc(Instant postedAtUtc) { this.postedAtUtc = postedAtUtc; }
}
