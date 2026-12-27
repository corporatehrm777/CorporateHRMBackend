package com.hrm.api.communications.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "notifications", indexes = @Index(name = "ix_notifications_tenant_created", columnList = "tenant_id, created_at_utc"))
public class Notification extends TenantScopedEntity {

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType = "";

    @Column(name = "title", nullable = false, length = 200)
    private String title = "";

    @Column(name = "message", nullable = false, length = 1000)
    private String message = "";

    @Column(name = "reference_entity", length = 64)
    private String referenceEntity;

    @Column(name = "reference_id", length = 64)
    private String referenceId;

    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getReferenceEntity() { return referenceEntity; }
    public void setReferenceEntity(String referenceEntity) { this.referenceEntity = referenceEntity; }
    public String getReferenceId() { return referenceId; }
    public void setReferenceId(String referenceId) { this.referenceId = referenceId; }
}
