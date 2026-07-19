package com.medical.health.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record StockTransferRequest(
        @NotNull UUID itemId,
        @NotNull UUID sourceWarehouseId,
        @NotNull UUID destinationWarehouseId,
        @Positive int quantity,
        @Size(max = 500) String reason
) {
}
