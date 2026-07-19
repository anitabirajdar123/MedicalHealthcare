package com.medical.health.entity;

/**
 * Delivery channel for a notification. Each channel is served by its own
 * {@code NotificationSender} implementation.
 */
public enum NotificationChannel {
    EMAIL,
    SMS,
    WHATSAPP,
    PUSH
}
