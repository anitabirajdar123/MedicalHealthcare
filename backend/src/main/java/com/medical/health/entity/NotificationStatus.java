package com.medical.health.entity;

/**
 * Lifecycle of a queued notification.
 *
 * <p>{@link #PENDING} rows are what the dispatcher claims. A delivery failure returns the row to
 * {@code PENDING} with a later {@code nextAttemptAt} until the attempt budget is exhausted, at
 * which point it becomes {@link #FAILED} and is left for manual retry.</p>
 */
public enum NotificationStatus {
    PENDING,
    SENT,
    FAILED,
    CANCELLED
}
