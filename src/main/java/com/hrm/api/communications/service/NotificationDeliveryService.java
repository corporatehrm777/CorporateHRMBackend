package com.hrm.api.communications.service;

import com.hrm.api.communications.domain.CommunicationEnums.EmailDeliveryStatus;
import com.hrm.api.communications.repository.NotificationRecipientRepository;
import com.hrm.api.shared.config.HrmProperties;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Records the email outcome per recipient in its own transaction (called from the async dispatcher). */
@Service
public class NotificationDeliveryService {


    private final NotificationRecipientRepository recipientRepository;
    private final Clock clock;
    private final int maxErrorLength;

    public NotificationDeliveryService(NotificationRecipientRepository recipientRepository, Clock clock, HrmProperties properties) {
        this.recipientRepository = recipientRepository;
        this.clock = clock;
        this.maxErrorLength = properties.limits().notificationErrorMaxLength();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordEmailOutcome(UUID recipientRowId, boolean sent, String error) {
        recipientRepository.findById(recipientRowId).ifPresent(r -> {
            r.setEmailStatus(sent ? EmailDeliveryStatus.Sent : EmailDeliveryStatus.Failed);
            r.setEmailAttemptedAtUtc(clock.instant());
            r.setEmailError(error == null ? null : error.substring(0, Math.min(error.length(), maxErrorLength)));
        });
    }
}
