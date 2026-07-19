package com.medical.health.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record PurchaseOrderLineRequest(
        @NotNull UUID itemId,
        @Positive int quantityOrdered,
        @NotNull @DecimalMin("0.0") BigDecimal unitPrice
) {
}
