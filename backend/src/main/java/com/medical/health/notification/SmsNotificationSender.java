package com.medical.health.notification;

import com.medical.health.config.NotificationProperties;
import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * SMS delivery.
 *
 * <p><strong>Not yet wired to a gateway.</strong> No SMS provider credentials exist in this
 * deployment, so the message is logged and reported as delivered when
 * {@code app.notifications.sms.simulated} is true (the default). Point {@link #dispatchToGateway}
 * at the real provider and set the flag to false to go live — the outbox, retry and audit
 * behaviour around it does not change.</p>
 */
@Component
public class SmsNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationSender.class);

    private final NotificationProperties properties;

    public SmsNotificationSender(NotificationProperties properties) {
        this.properties = properties;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.SMS;
    }

    @Override
    public void send(Notification notification) {
        if (properties.isSmsSimulated()) {
            log.info("[SIMULATED SMS] to={} body={}", notification.getRecipient(), notification.getBody());
            return;
        }
        dispatchToGateway(notification);
    }

    /**
     * Integration point for the SMS provider.
     *
     * @throws NotificationDeliveryException always, until a provider is configured
     */
    private void dispatchToGateway(Notification notification) {
        throw new NotificationDeliveryException(
                "No SMS gateway is configured; set app.notifications.sms.simulated=true or implement the provider call");
    }
}
