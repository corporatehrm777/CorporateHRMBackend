package com.hrm.api.communications.service;

import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.notification.EmailNotificationSender.EmailMessage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

/** Renders notification emails from {@code templates/email/notification.{html,txt}}. */
@Component
public class EmailComposer {

    private final String htmlTemplate;
    private final String textTemplate;
    private final HrmProperties.Notifications.Email settings;

    public EmailComposer(HrmProperties properties) {
        this.settings = properties.notifications().email();
        this.htmlTemplate = load("templates/email/notification.html");
        this.textTemplate = load("templates/email/notification.txt");
    }

    public EmailMessage compose(UUID tenantId, String companyName, String recipientEmail, String recipientName,
                                String title, String message, String eventType) {
        String subject = settings.subjectPrefix() + title;
        Map<String, String> values = Map.of(
            "subject", subject,
            "companyName", companyName == null ? "" : companyName,
            "recipientName", recipientName == null || recipientName.isBlank() ? recipientEmail : recipientName,
            "title", title,
            "message", message == null ? "" : message,
            "appUrl", settings.appBaseUrl(),
            "eventType", eventType);
        return new EmailMessage(tenantId, recipientEmail, recipientName, subject,
            render(textTemplate, values, UnaryOperator.identity()),
            render(htmlTemplate, values, HtmlUtils::htmlEscape),
            eventType);
    }

    private static String render(String template, Map<String, String> values, UnaryOperator<String> escape) {
        String out = template;
        for (Map.Entry<String, String> e : values.entrySet()) {
            out = out.replace("{{" + e.getKey() + "}}", escape.apply(e.getValue()));
        }
        return out;
    }

    private static String load(String path) {
        try {
            return new String(new ClassPathResource(path).getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Missing email template " + path, ex);
        }
    }
}
