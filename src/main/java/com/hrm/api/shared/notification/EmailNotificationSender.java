package com.hrm.api.shared.notification;

import java.util.UUID;

/** Outbound email port; the adapter is chosen by {@code hrm.notifications.email.provider}. */
public interface EmailNotificationSender {

    record EmailMessage(
        UUID tenantId,
        String recipientEmail,
        String recipientName,
        String subject,
        String textBody,
        String htmlBody,
        String eventType
    ) {}

    /** Sends the message; throws {@link EmailDeliveryException} when the provider rejects it. */
    void send(EmailMessage message);

    /** Name shown in operational endpoints (e.g. "SMTP smtp.example.com:587"). */
    String describe();

    class EmailDeliveryException extends RuntimeException {
        public EmailDeliveryException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
