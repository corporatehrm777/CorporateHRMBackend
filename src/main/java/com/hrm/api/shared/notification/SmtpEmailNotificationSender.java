package com.hrm.api.shared.notification;

import com.hrm.api.shared.config.HrmProperties;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Production adapter ({@code provider=SMTP}): delivers through any SMTP relay (Amazon SES SMTP,
 * SendGrid, Microsoft 365, Postfix, ...). Credentials come from environment variables only.
 * STARTTLS is required when enabled, so credentials never travel in clear text.
 */
@Component
@ConditionalOnProperty(name = "hrm.notifications.email.provider", havingValue = "SMTP")
public class SmtpEmailNotificationSender implements EmailNotificationSender {

    private final JavaMailSenderImpl mailSender;
    private final HrmProperties.Notifications.Email settings;

    public SmtpEmailNotificationSender(HrmProperties properties) {
        this.settings = properties.notifications().email();
        HrmProperties.Notifications.Smtp smtp = settings.smtp();
        if (smtp.host() == null || smtp.host().isBlank()) {
            throw new IllegalStateException("HRM_SMTP_HOST must be set when HRM_EMAIL_PROVIDER=SMTP.");
        }
        if (smtp.auth() && (smtp.username() == null || smtp.username().isBlank())) {
            throw new IllegalStateException("HRM_SMTP_USERNAME must be set when SMTP authentication is enabled.");
        }
        mailSender = new JavaMailSenderImpl();
        mailSender.setHost(smtp.host().trim());
        mailSender.setPort(smtp.port());
        mailSender.setDefaultEncoding(StandardCharsets.UTF_8.name());
        if (smtp.auth()) {
            mailSender.setUsername(smtp.username());
            mailSender.setPassword(smtp.password());
        }
        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", String.valueOf(smtp.auth()));
        props.put("mail.smtp.starttls.enable", String.valueOf(smtp.startTls()));
        props.put("mail.smtp.starttls.required", String.valueOf(smtp.startTls()));
        props.put("mail.smtp.ssl.checkserveridentity", "true");
        props.put("mail.smtp.connectiontimeout", String.valueOf(smtp.connectTimeout().toMillis()));
        props.put("mail.smtp.timeout", String.valueOf(smtp.readTimeout().toMillis()));
        props.put("mail.smtp.writetimeout", String.valueOf(smtp.readTimeout().toMillis()));
    }

    @Override
    public void send(EmailMessage message) {
        try {
            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, true, StandardCharsets.UTF_8.name());
            if (settings.fromName() != null && !settings.fromName().isBlank()) {
                helper.setFrom(settings.fromAddress(), settings.fromName());
            } else {
                helper.setFrom(settings.fromAddress());
            }
            if (settings.replyTo() != null && !settings.replyTo().isBlank()) {
                helper.setReplyTo(settings.replyTo());
            }
            helper.setTo(message.recipientEmail());
            helper.setSubject(message.subject());
            helper.setText(message.textBody(), message.htmlBody());
            mailSender.send(mime);
        } catch (MessagingException | UnsupportedEncodingException | MailException ex) {
            throw new EmailDeliveryException("SMTP delivery failed: " + ex.getClass().getSimpleName(), ex);
        }
    }

    @Override
    public String describe() {
        return "SMTP " + mailSender.getHost() + ":" + mailSender.getPort();
    }
}
