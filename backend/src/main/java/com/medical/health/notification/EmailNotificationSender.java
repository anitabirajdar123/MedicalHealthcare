package com.medical.health.notification;

import com.medical.health.config.NotificationProperties;
import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Delivers email through the configured SMTP server.
 */
@Component
public class EmailNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationSender.class);

    private final JavaMailSender mailSender;
    private final NotificationProperties properties;

    public EmailNotificationSender(JavaMailSender mailSender, NotificationProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void send(Notification notification) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.getEmailFrom());
        message.setTo(notification.getRecipient());
        message.setSubject(notification.getSubject() == null ? "" : notification.getSubject());
        message.setText(notification.getBody());

        try {
            mailSender.send(message);
            log.debug("Email notification {} sent to {}", notification.getId(), notification.getRecipient());
        } catch (MailException ex) {
            // Wrapped so the dispatcher treats SMTP trouble as a retryable failure.
            throw new NotificationDeliveryException("SMTP delivery failed: " + ex.getMessage(), ex);
        }
    }
}
