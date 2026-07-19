package com.medical.health.dto.report;

import java.math.BigDecimal;

/** On-hand quantity and value for one item in one warehouse. */
public record InventoryValuationRow(
        String itemCode,
        String itemName,
        String warehouseName,
        long quantityOnHand,
        BigDecimal unitCost,
        int reorderLevel) {
}
