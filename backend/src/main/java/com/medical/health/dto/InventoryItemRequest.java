package com.medical.health.dto;

import com.medical.health.entity.ItemCategory;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record InventoryItemRequest(
        @NotNull UUID hospitalId,
        UUID preferredSupplierId,
        @NotBlank @Size(max = 100) String itemCode,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 500) String description,
        @NotNull ItemCategory category,
        @NotBlank @Size(max = 50) String unitOfMeasure,
        @PositiveOrZero int reorderLevel,
        @NotNull @DecimalMin("0.0") BigDecimal unitCost,
        boolean batchTracked
) {
}
