package com.hrm.api.communications.service;

import com.hrm.api.accesscontrol.dto.AccessControlDtos.UserContact;
import com.hrm.api.accesscontrol.service.UserAccountService;
import com.hrm.api.communications.domain.CommunicationEnums.EmailDeliveryStatus;
import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.domain.Notification;
import com.hrm.api.communications.domain.NotificationRecipient;
import com.hrm.api.communications.event.EmailDispatchRequestedEvent;
import com.hrm.api.communications.repository.NotificationRecipientRepository;
import com.hrm.api.communications.repository.NotificationRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public API of the communications module for other features. In-app notifications are written in
 * the caller's transaction (notification history, SRS 13); emails are sent asynchronously after
 * commit and their delivery outcome is recorded per recipient. Channels follow the company's
 * notification settings.
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationRecipientRepository recipientRepository;
    private final NotificationSettingsService settings;
    private final UserAccountService users;
    private final ApplicationEventPublisher events;

    public NotificationService(
        NotificationRepository notificationRepository,
        NotificationRecipientRepository recipientRepository,
        NotificationSettingsService settings,
        UserAccountService users,
        ApplicationEventPublisher events
    ) {
        this.notificationRepository = notificationRepository;
        this.recipientRepository = recipientRepository;
        this.settings = settings;
        this.users = users;
        this.events = events;
    }

    @Transactional
    public void notifyEmployee(UUID tenantId, UUID employeeId, NotificationEventType eventType, String title, String message,
                               String referenceEntity, String referenceId) {
        if (employeeId != null) {
            notifyEmployees(tenantId, List.of(employeeId), eventType, title, message, referenceEntity, referenceId);
        }
    }

    @Transactional
    public void notifyEmployees(UUID tenantId, Collection<UUID> employeeIds, NotificationEventType eventType, String title, String message,
                                String referenceEntity, String referenceId) {
        dispatch(tenantId, users.contactsForEmployees(tenantId, employeeIds), eventType, title, message, referenceEntity, referenceId);
    }

    /** Notifies every active user whose role grants {@code permissionCode}, e.g. all HR approvers. */
    @Transactional
    public void notifyPermissionHolders(UUID tenantId, String permissionCode, NotificationEventType eventType, String title,
                                        String message, String referenceEntity, String referenceId) {
        dispatch(tenantId, users.contactsWithPermission(tenantId, permissionCode), eventType, title, message, referenceEntity, referenceId);
    }

    @Transactional
    public void dispatch(UUID tenantId, List<UserContact> candidates, NotificationEventType eventType, String title, String message,
                         String referenceEntity, String referenceId) {
        Map<UUID, UserContact> recipients = new LinkedHashMap<>();
        candidates.stream().filter(UserContact::isActive).forEach(u -> recipients.putIfAbsent(u.userId(), u));
        NotificationSettingsService.Channels channels = settings.channelsFor(tenantId, eventType);
        if (recipients.isEmpty() || !channels.any()) {
            return;
        }
        Notification notification = new Notification();
        notification.setTenantId(tenantId);
        notification.setEventType(eventType.name());
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setReferenceEntity(referenceEntity);
        notification.setReferenceId(referenceId);
        notificationRepository.save(notification);

        List<EmailDispatchRequestedEvent.Recipient> emails = new ArrayList<>();
        for (UserContact user : recipients.values()) {
            NotificationRecipient recipient = new NotificationRecipient();
            recipient.setTenantId(tenantId);
            recipient.setNotificationId(notification.getId());
            recipient.setUserId(user.userId());
            recipient.setInApp(channels.inApp());
            boolean sendEmail = channels.email() && user.email() != null && !user.email().isBlank();
            recipient.setEmailStatus(sendEmail ? EmailDeliveryStatus.Pending : EmailDeliveryStatus.NotRequested);
            recipientRepository.save(recipient);
            if (sendEmail) {
                emails.add(new EmailDispatchRequestedEvent.Recipient(recipient.getId(), user.email(), user.fullName()));
            }
        }
        if (!emails.isEmpty()) {
            events.publishEvent(new EmailDispatchRequestedEvent(tenantId, emails, title, message, eventType.name()));
        }
    }
}
