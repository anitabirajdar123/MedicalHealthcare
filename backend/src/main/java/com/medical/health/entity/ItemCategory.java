package com.medical.health.entity;

/**
 * Classification of an inventory item. Drives reporting and issue-policy decisions.
 */
public enum ItemCategory {
    MEDICAL_EQUIPMENT,
    CONSUMABLE,
    SURGICAL,
    REAGENT,
    STATIONERY,
    OTHER
}
