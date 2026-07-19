package com.medical.health.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PurchaseOrderRequest(
        @NotNull UUID hospitalId,
        @NotNull UUID supplierId,
        @NotNull UUID warehouseId,
        @NotNull LocalDate orderDate,
        LocalDate expectedDeliveryDate,
        @Size(max = 500) String notes,
        @NotEmpty @Valid List<PurchaseOrderLineRequest> lines
) {
}
