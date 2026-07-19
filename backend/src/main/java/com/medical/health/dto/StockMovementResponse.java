package com.medical.health.dto;

import com.medical.health.entity.StockMovementType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record StockMovementResponse(
        UUID id,
        UUID itemId,
        String itemName,
        UUID warehouseId,
        String warehouseName,
        StockMovementType movementType,
        int quantityDelta,
        BigDecimal unitCost,
        String batchNumber,
        LocalDate expiryDate,
        String referenceType,
        UUID referenceId,
        String notes,
        String performedBy,
        Instant createdAt
) {
}
