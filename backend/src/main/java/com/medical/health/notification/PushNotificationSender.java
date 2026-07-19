package com.medical.health.notification;

import com.medical.health.config.NotificationProperties;
import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationChannel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Mobile push delivery.
 *
 * <p><strong>Not yet wired to a provider.</strong> Simulated by default; {@link #dispatchToProvider}
 * is where a push service (for example FCM) would be called. The notification's {@code recipient}
 * carries the device token for this channel.</p>
 */
@Component
public class PushNotificationSender implements NotificationSender {

    private static final Logger log = LoggerFactory.getLogger(PushNotificationSender.class);

    private final NotificationProperties properties;

    public PushNotificationSender(NotificationProperties properties) {
        this.properties = properties;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.PUSH;
    }

    @Override
    public void send(Notification notification) {
        if (properties.isPushSimulated()) {
            log.info("[SIMULATED PUSH] token={} title={} body={}",
                    notification.getRecipient(), notification.getSubject(), notification.getBody());
            return;
        }
        dispatchToProvider(notification);
    }

    /**
     * Integration point for the push provider.
     *
     * @throws NotificationDeliveryException always, until a provider is configured
     */
    private void dispatchToProvider(Notification notification) {
        throw new NotificationDeliveryException(
                "No push provider is configured; set app.notifications.push.simulated=true or implement the provider call");
    }
}
