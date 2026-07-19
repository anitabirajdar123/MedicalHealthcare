package com.medical.health.service;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.StockBalanceResponse;
import com.medical.health.dto.StockMovementRequest;
import com.medical.health.dto.StockMovementResponse;
import com.medical.health.dto.StockTransferRequest;
import com.medical.health.dto.StockTransferResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

/**
 * Owns every write to the stock ledger. No other service may append ledger rows directly, so the
 * negative-stock and batch-tracking rules are enforced in exactly one place.
 */
public interface StockService {

    StockMovementResponse recordMovement(StockMovementRequest request);

    /**
     * Records a movement traceable to an originating document.
     *
     * @param referenceType originating document type, e.g. {@code PURCHASE_ORDER}
     * @param referenceId   identifier of the originating document
     */
    StockMovementResponse recordMovement(StockMovementRequest request, String referenceType, UUID referenceId);

    StockTransferResponse transfer(StockTransferRequest request);

    long getBalance(UUID itemId, UUID warehouseId);

    List<StockBalanceResponse> getBalances(UUID hospitalId, UUID warehouseId);

    List<StockBalanceResponse> getLowStock(UUID hospitalId);

    PageResponse<StockMovementResponse> getMovements(UUID itemId, UUID warehouseId, Pageable pageable);
}
