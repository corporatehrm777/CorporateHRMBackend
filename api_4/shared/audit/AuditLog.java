package com.hrm.api.shared.audit;

import com.hrm.api.shared.domain.BaseEntity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_logs", indexes = {
    @Index(name = "ix_audit_logs_tenant_time", columnList = "tenant_id, timestamp_utc"),
    @Index(name = "ix_audit_logs_tenant_entity_time", columnList = "tenant_id, entity_name, timestamp_utc"),
    @Index(name = "ix_audit_logs_entity_time", columnList = "entity_name, timestamp_utc"),
    @Index(name = "ix_audit_logs_time", columnList = "timestamp_utc")
})
public class AuditLog extends BaseEntity {

    @Column(name = "tenant_id")
    private UUID tenantId;

    @Column(name = "actor_user_id")
    private UUID actorUserId;

    @Column(name = "actor_email", length = 200)
    private String actorEmail = "";

    @Column(name = "entity_name", nullable = false, length = 100)
    private String entityName = "";

    @Column(name = "entity_id", nullable = false, length = 100)
    private String entityId = "";

    @Column(name = "action", nullable = false, length = 50)
    private String action = "";

    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    @Column(name = "old_values_json")
    private String oldValuesJson;

    @JdbcTypeCode(SqlTypes.LONG32VARCHAR)
    @Column(name = "new_values_json")
    private String newValuesJson;

    @Column(name = "correlation_id", length = 100)
    private String correlationId = "";

    @Column(name = "timestamp_utc", nullable = false)
    private Instant timestampUtc;

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }
    public UUID getActorUserId() { return actorUserId; }
    public void setActorUserId(UUID actorUserId) { this.actorUserId = actorUserId; }
    public String getActorEmail() { return actorEmail; }
    public void setActorEmail(String actorEmail) { this.actorEmail = actorEmail; }
    public String getEntityName() { return entityName; }
    public void setEntityName(String entityName) { this.entityName = entityName; }
    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getOldValuesJson() { return oldValuesJson; }
    public void setOldValuesJson(String oldValuesJson) { this.oldValuesJson = oldValuesJson; }
    public String getNewValuesJson() { return newValuesJson; }
    public void setNewValuesJson(String newValuesJson) { this.newValuesJson = newValuesJson; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
    public Instant getTimestampUtc() { return timestampUtc; }
    public void setTimestampUtc(Instant timestampUtc) { this.timestampUtc = timestampUtc; }
}
