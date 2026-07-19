package com.medical.health.dto;

import java.util.UUID;

/**
 * On-hand stock for one item in one warehouse, with the low-stock flag resolved for the caller.
 */
public record StockBalanceResponse(
        UUID itemId,
        String itemCode,
        String itemName,
        UUID warehouseId,
        String warehouseName,
        long quantityOnHand,
        int reorderLevel,
        boolean lowStock
) {

    /**
     * Derives the API shape from a ledger aggregation, flagging balances at or below reorder level.
     */
    public static StockBalanceResponse from(StockBalanceView view) {
        return new StockBalanceResponse(
                view.itemId(),
                view.itemCode(),
                view.itemName(),
                view.warehouseId(),
                view.warehouseName(),
                view.quantityOnHand(),
                view.reorderLevel(),
                view.quantityOnHand() <= view.reorderLevel()
        );
    }
}
