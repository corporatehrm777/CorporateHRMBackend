package com.hrm.api.communications.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One user's copy of a notification, with in-app read state and email delivery outcome. */
@Entity
@Table(name = "notification_recipients", indexes = {
    @Index(name = "ix_notification_recipients_tenant_user_created", columnList = "tenant_id, user_id, in_app, created_at_utc"),
    @Index(name = "ix_notification_recipients_tenant_email", columnList = "tenant_id, email_status")
})
public class NotificationRecipient extends TenantScopedEntity {

    @Column(name = "notification_id", nullable = false)
    private UUID notificationId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    /** False when the company switched the in-app channel off for this event (kept for delivery history). */
    @Column(name = "in_app", nullable = false)
    private boolean inApp = true;

    @Column(name = "is_read", nullable = false)
    private boolean isRead;

    @Column(name = "read_at_utc")
    private Instant readAtUtc;

    @Enumerated(EnumType.STRING)
    @Column(name = "email_status", nullable = false, length = 16)
    private CommunicationEnums.EmailDeliveryStatus emailStatus = CommunicationEnums.EmailDeliveryStatus.NotRequested;

    @Column(name = "email_attempted_at_utc")
    private Instant emailAttemptedAtUtc;

    @Column(name = "email_error", length = 500)
    private String emailError;

    public UUID getNotificationId() { return notificationId; }
    public void setNotificationId(UUID notificationId) { this.notificationId = notificationId; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public boolean isInApp() { return inApp; }
    public void setInApp(boolean inApp) { this.inApp = inApp; }
    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }
    public Instant getReadAtUtc() { return readAtUtc; }
    public void setReadAtUtc(Instant readAtUtc) { this.readAtUtc = readAtUtc; }
    public CommunicationEnums.EmailDeliveryStatus getEmailStatus() { return emailStatus; }
    public void setEmailStatus(CommunicationEnums.EmailDeliveryStatus emailStatus) { this.emailStatus = emailStatus; }
    public Instant getEmailAttemptedAtUtc() { return emailAttemptedAtUtc; }
    public void setEmailAttemptedAtUtc(Instant emailAttemptedAtUtc) { this.emailAttemptedAtUtc = emailAttemptedAtUtc; }
    public String getEmailError() { return emailError; }
    public void setEmailError(String emailError) { this.emailError = emailError; }
}
