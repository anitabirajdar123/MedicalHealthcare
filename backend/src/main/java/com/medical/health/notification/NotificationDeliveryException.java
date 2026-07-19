package com.medical.health.notification;

/**
 * Raised when a channel fails to deliver a message. Treated as retryable by the dispatcher.
 */
public class NotificationDeliveryException extends RuntimeException {

    public NotificationDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }

    public NotificationDeliveryException(String message) {
        super(message);
    }
}
