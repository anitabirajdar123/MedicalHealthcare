package com.medical.health.dto;

import com.medical.health.entity.PurchaseOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PurchaseOrderResponse(
        UUID id,
        UUID hospitalId,
        UUID supplierId,
        String supplierName,
        UUID warehouseId,
        String warehouseName,
        String orderNumber,
        PurchaseOrderStatus status,
        LocalDate orderDate,
        LocalDate expectedDeliveryDate,
        BigDecimal totalAmount,
        String notes,
        List<PurchaseOrderLineResponse> lines,
        Instant createdAt,
        Instant updatedAt
) {
}
