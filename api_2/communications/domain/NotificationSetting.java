package com.hrm.api.communications.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Company choice of channels for one notification event (PND-012). Missing rows use the defaults. */
@Entity
@Table(name = "notification_settings", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "event_type"}))
public class NotificationSetting extends TenantScopedEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 48)
    private CommunicationEnums.NotificationEventType eventType;

    @Column(name = "in_app_enabled", nullable = false)
    private boolean inAppEnabled;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled;

    public CommunicationEnums.NotificationEventType getEventType() { return eventType; }
    public void setEventType(CommunicationEnums.NotificationEventType eventType) { this.eventType = eventType; }
    public boolean isInAppEnabled() { return inAppEnabled; }
    public void setInAppEnabled(boolean inAppEnabled) { this.inAppEnabled = inAppEnabled; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public void setEmailEnabled(boolean emailEnabled) { this.emailEnabled = emailEnabled; }
}
