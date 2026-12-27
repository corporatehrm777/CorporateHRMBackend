package com.hrm.api.shared.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Development adapter ({@code provider=LOG}): logs the dispatch with the recipient masked (no PII in logs). */
@Component
@ConditionalOnProperty(name = "hrm.notifications.email.provider", havingValue = "LOG", matchIfMissing = true)
public class LoggingEmailNotificationSender implements EmailNotificationSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailNotificationSender.class);

    @Override
    public void send(EmailMessage message) {
        log.info("Email dispatched [tenant={}, event={}, to={}, subject={}]",
            message.tenantId(), message.eventType(), mask(message.recipientEmail()), message.subject());
    }

    @Override
    public String describe() {
        return "LOG (emails are written to the application log)";
    }

    static String mask(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        int at = email.indexOf('@');
        return (at <= 1 ? "*" : email.charAt(0) + "***") + email.substring(at);
    }
}
