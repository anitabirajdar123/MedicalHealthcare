package com.medical.health.dto;

import java.time.Instant;
import java.util.UUID;

public record StockTransferResponse(
        UUID id,
        String transferNumber,
        UUID itemId,
        String itemName,
        UUID sourceWarehouseId,
        String sourceWarehouseName,
        UUID destinationWarehouseId,
        String destinationWarehouseName,
        int quantity,
        String reason,
        String transferredBy,
        Instant createdAt
) {
}
