package com.medical.health.dto;

import com.medical.health.entity.StockMovementType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Records a manual stock movement (issue, damage, return or adjustment).
 *
 * <p>{@code quantity} is absolute for directional movement types; for
 * {@link StockMovementType#ADJUSTMENT} it is signed, so a stock count correction can go either
 * way. The service rejects a zero quantity.</p>
 */
public record StockMovementRequest(
        @NotNull UUID itemId,
        @NotNull UUID warehouseId,
        @NotNull StockMovementType movementType,
        int quantity,
        @DecimalMin("0.0") BigDecimal unitCost,
        @Size(max = 100) String batchNumber,
        LocalDate expiryDate,
        @Size(max = 500) String notes
) {
}
