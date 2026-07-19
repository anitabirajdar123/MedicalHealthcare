package com.medical.health.entity;

/**
 * Lifecycle of a purchase order. Stock is only ever created by receiving against an
 * {@link #APPROVED} or {@link #PARTIALLY_RECEIVED} order.
 */
public enum PurchaseOrderStatus {
    DRAFT,
    SUBMITTED,
    APPROVED,
    PARTIALLY_RECEIVED,
    RECEIVED,
    CANCELLED
}
