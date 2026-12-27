package com.hrm.api.communications.event;

import java.util.List;
import java.util.UUID;

/** Internal event: send these emails only after the notification transaction has committed. */
public record EmailDispatchRequestedEvent(UUID tenantId, List<Recipient> recipients, String subject, String body, String eventType) {

    /** {@code recipientRowId} identifies the notification_recipients row whose delivery status is updated. */
    public record Recipient(UUID recipientRowId, String email, String fullName) {}
}
