package com.medical.health.dto;

import com.medical.health.entity.ItemCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record InventoryItemResponse(
        UUID id,
        UUID hospitalId,
        UUID preferredSupplierId,
        String preferredSupplierName,
        String itemCode,
        String name,
        String description,
        ItemCategory category,
        String unitOfMeasure,
        int reorderLevel,
        BigDecimal unitCost,
        boolean batchTracked,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
