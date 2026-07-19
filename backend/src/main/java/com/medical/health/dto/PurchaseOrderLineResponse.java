package com.medical.health.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PurchaseOrderLineResponse(
        UUID id,
        UUID itemId,
        String itemCode,
        String itemName,
        int quantityOrdered,
        int quantityReceived,
        int outstandingQuantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}
