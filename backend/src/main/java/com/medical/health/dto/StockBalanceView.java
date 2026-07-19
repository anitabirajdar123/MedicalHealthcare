package com.medical.health.dto;

import java.util.UUID;

/**
 * Aggregation target for JPQL constructor expressions over the stock ledger.
 *
 * <p>Internal to the persistence layer — {@link StockBalanceResponse} is the API-facing shape.
 * {@code quantityOnHand} is a {@code long} because JPA {@code SUM} widens to {@code Long}.</p>
 */
public record StockBalanceView(
        UUID itemId,
        String itemCode,
        String itemName,
        UUID warehouseId,
        String warehouseName,
        long quantityOnHand,
        int reorderLevel
) {
}
