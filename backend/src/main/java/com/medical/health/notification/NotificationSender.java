package com.medical.health.notification;

import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationChannel;

/**
 * Strategy for delivering a notification over one channel.
 *
 * <p>Adding a channel means adding an implementation; the dispatcher resolves senders by
 * {@link #channel()} and needs no change.</p>
 */
public interface NotificationSender {

    /**
     * @return the channel this sender serves
     */
    NotificationChannel channel();

    /**
     * Delivers the message.
     *
     * @throws NotificationDeliveryException when delivery fails and should be retried
     */
    void send(Notification notification);
}
