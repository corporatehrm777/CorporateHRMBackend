package com.hrm.api.communications.service;

import com.hrm.api.communications.event.EmailDispatchRequestedEvent;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.notification.EmailNotificationSender;
import com.hrm.api.shared.tenancy.TenantScopeRunner;
import com.hrm.api.tenants.service.TenantQueryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Sends emails off the request thread and only for committed notifications. Each email is retried
 * {@code hrm.notifications.email.max-attempts} times with linear back-off, then marked failed.
 */
@Component
public class EmailDispatchListener {

    private static final Logger log = LoggerFactory.getLogger(EmailDispatchListener.class);

    private final EmailNotificationSender sender;
    private final EmailComposer composer;
    private final NotificationDeliveryService delivery;
    private final TenantQueryService tenants;
    private final TenantScopeRunner tenantScope;
    private final HrmProperties.Notifications.Email settings;

    public EmailDispatchListener(EmailNotificationSender sender, EmailComposer composer, NotificationDeliveryService delivery,
                                 TenantQueryService tenants, TenantScopeRunner tenantScope, HrmProperties properties) {
        this.sender = sender;
        this.composer = composer;
        this.delivery = delivery;
        this.tenants = tenants;
        this.tenantScope = tenantScope;
        this.settings = properties.notifications().email();
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onEmailDispatchRequestedEvent(EmailDispatchRequestedEvent event) {
        tenantScope.asTenant(event.tenantId(), () -> {
            String companyName = tenants.findSummary(event.tenantId()).map(t -> t.companyName()).orElse("");
            for (EmailDispatchRequestedEvent.Recipient recipient : event.recipients()) {
                var message = composer.compose(event.tenantId(), companyName, recipient.email(), recipient.fullName(),
                    event.subject(), event.body(), event.eventType());
                String error = deliver(message);
                delivery.recordEmailOutcome(recipient.recipientRowId(), error == null, error);
            }
            return null;
        });
    }

    /** Returns {@code null} on success, otherwise the last error message. */
    private String deliver(EmailNotificationSender.EmailMessage message) {
        String error = null;
        for (int attempt = 1; attempt <= settings.maxAttempts(); attempt++) {
            try {
                sender.send(message);
                return null;
            } catch (RuntimeException ex) {
                error = ex.getMessage();
                log.warn("Email attempt {}/{} failed for tenant {} event {}", attempt, settings.maxAttempts(),
                    message.tenantId(), message.eventType(), ex);
                if (attempt < settings.maxAttempts() && !sleep(settings.retryBackoff().multipliedBy(attempt).toMillis())) {
                    break;
                }
            }
        }
        return error;
    }

    private static boolean sleep(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
