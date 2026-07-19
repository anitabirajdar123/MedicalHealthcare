package com.medical.health.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Goods received against a purchase order. Each entry books stock into the order's warehouse and
 * advances the matching line's received quantity.
 */
public record GoodsReceiptRequest(
        @NotEmpty @Valid List<ReceiptLine> lines
) {

    /**
     * @param lineId          purchase order line being received against
     * @param quantityReceived quantity delivered in this receipt; may not exceed the outstanding amount
     */
    public record ReceiptLine(
            @NotNull UUID lineId,
            @Positive int quantityReceived,
            @Size(max = 100) String batchNumber,
            LocalDate expiryDate
    ) {
    }
}
