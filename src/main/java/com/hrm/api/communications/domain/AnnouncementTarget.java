package com.hrm.api.communications.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "announcement_targets", indexes = @Index(name = "ix_announcement_targets_tenant_announcement", columnList = "tenant_id, announcement_id"))
public class AnnouncementTarget extends TenantScopedEntity {

    @Column(name = "announcement_id", nullable = false)
    private UUID announcementId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 24)
    private CommunicationEnums.AnnouncementTargetType targetType = CommunicationEnums.AnnouncementTargetType.Company;

    @Column(name = "target_entity_id")
    private UUID targetEntityId;

    public UUID getAnnouncementId() { return announcementId; }
    public void setAnnouncementId(UUID announcementId) { this.announcementId = announcementId; }
    public CommunicationEnums.AnnouncementTargetType getTargetType() { return targetType; }
    public void setTargetType(CommunicationEnums.AnnouncementTargetType targetType) { this.targetType = targetType; }
    public UUID getTargetEntityId() { return targetEntityId; }
    public void setTargetEntityId(UUID targetEntityId) { this.targetEntityId = targetEntityId; }
}
