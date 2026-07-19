package com.medical.health.notification;

import com.medical.health.config.NotificationProperties;
import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * WhatsApp Business delivery.
 *
 * <p><strong>Not yet wired to a gateway.</strong> Behaves like {@link SmsNotificationSender}:
 * simulated by default, with {@link #dispatchToGateway} as the integration point. Note that the
 * WhatsApp Business API only permits pre-approved message templates outside a customer service
 * window, so the stored template code should map to an approved template when this is wired up.</p>
 */
@Component
public class WhatsAppNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppNotificationSender.class);

    private final NotificationProperties properties;

    public WhatsAppNotificationSender(NotificationProperties properties) {
        this.properties = properties;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.WHATSAPP;
    }

    @Override
    public void send(Notification notification) {
        if (properties.isWhatsappSimulated()) {
            log.info("[SIMULATED WHATSAPP] to={} template={} body={}",
                    notification.getRecipient(), notification.getTemplateCode(), notification.getBody());
            return;
        }
        dispatchToGateway(notification);
    }

    /**
     * Integration point for the WhatsApp Business provider.
     *
     * @throws NotificationDeliveryException always, until a provider is configured
     */
    private void dispatchToGateway(Notification notification) {
        throw new NotificationDeliveryException(
                "No WhatsApp gateway is configured; set app.notifications.whatsapp.simulated=true or implement the provider call");
    }
}
