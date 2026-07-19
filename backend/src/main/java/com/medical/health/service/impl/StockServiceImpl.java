package com.medical.health.service.impl;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.StockBalanceResponse;
import com.medical.health.dto.StockMovementRequest;
import com.medical.health.dto.StockMovementResponse;
import com.medical.health.dto.StockTransferRequest;
import com.medical.health.dto.StockTransferResponse;
import com.medical.health.entity.InventoryItem;
import com.medical.health.entity.StockLedgerEntry;
import com.medical.health.entity.StockMovementType;
import com.medical.health.entity.StockTransfer;
import com.medical.health.entity.Warehouse;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.mapper.StockMapper;
import com.medical.health.repository.InventoryItemRepository;
import com.medical.health.repository.StockLedgerEntryRepository;
import com.medical.health.repository.StockTransferRepository;
import com.medical.health.repository.WarehouseRepository;
import com.medical.health.service.StockService;
import com.medical.health.utils.DocumentNumberGenerator;
import com.medical.health.utils.SecurityUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Single writer for the stock ledger.
 *
 * <p>Every mutating method locks the item row before reading the balance, so the
 * check-then-append sequence cannot interleave with a competing movement and drive stock
 * negative.</p>
 */
@Service
@Transactional
public class StockServiceImpl implements StockService {

    private static final String TRANSFER_REFERENCE = "STOCK_TRANSFER";
    private static final String TRANSFER_PREFIX = "TRF";

    private final StockLedgerEntryRepository ledgerRepository;
    private final StockTransferRepository transferRepository;
    private final InventoryItemRepository itemRepository;
    private final WarehouseRepository warehouseRepository;
    private final StockMapper stockMapper;
    private final DocumentNumberGenerator numberGenerator;

    public StockServiceImpl(StockLedgerEntryRepository ledgerRepository,
                            StockTransferRepository transferRepository,
                            InventoryItemRepository itemRepository,
                            WarehouseRepository warehouseRepository,
                            StockMapper stockMapper,
                            DocumentNumberGenerator numberGenerator) {
        this.ledgerRepository = ledgerRepository;
        this.transferRepository = transferRepository;
        this.itemRepository = itemRepository;
        this.warehouseRepository = warehouseRepository;
        this.stockMapper = stockMapper;
        this.numberGenerator = numberGenerator;
    }

    @Override
    public StockMovementResponse recordMovement(StockMovementRequest request) {
        return recordMovement(request, null, null);
    }

    @Override
    public StockMovementResponse recordMovement(StockMovementRequest request, String referenceType, UUID referenceId) {
        InventoryItem item = lockItem(request.itemId());
        Warehouse warehouse = findWarehouse(request.warehouseId());

        int delta = request.movementType().toDelta(request.quantity());
        if (delta == 0) {
            throw new BadRequestException("Movement quantity must not be zero");
        }
        validateBatchDetails(item, request);
        if (delta < 0) {
            assertSufficientStock(item, warehouse, delta);
        }

        StockLedgerEntry entry = new StockLedgerEntry();
        entry.setItem(item);
        entry.setWarehouse(warehouse);
        entry.setMovementType(request.movementType());
        entry.setQuantityDelta(delta);
        entry.setUnitCost(request.unitCost() != null ? request.unitCost() : item.getUnitCost());
        entry.setBatchNumber(request.batchNumber());
        entry.setExpiryDate(request.expiryDate());
        entry.setReferenceType(referenceType);
        entry.setReferenceId(referenceId);
        entry.setNotes(request.notes());
        entry.setPerformedBy(SecurityUtils.getCurrentUsername());

        return stockMapper.toMovementResponse(ledgerRepository.save(entry));
    }

    @Override
    public StockTransferResponse transfer(StockTransferRequest request) {
        if (request.sourceWarehouseId().equals(request.destinationWarehouseId())) {
            throw new BadRequestException("Source and destination warehouses must differ");
        }

        InventoryItem item = lockItem(request.itemId());
        Warehouse source = findWarehouse(request.sourceWarehouseId());
        Warehouse destination = findWarehouse(request.destinationWarehouseId());
        assertSufficientStock(item, source, -request.quantity());

        StockTransfer transfer = new StockTransfer();
        transfer.setTransferNumber(numberGenerator.generate(
                TRANSFER_PREFIX, transferRepository::existsByTransferNumberIgnoreCase));
        transfer.setItem(item);
        transfer.setSourceWarehouse(source);
        transfer.setDestinationWarehouse(destination);
        transfer.setQuantity(request.quantity());
        transfer.setReason(request.reason());
        transfer.setTransferredBy(SecurityUtils.getCurrentUsername());
        StockTransfer saved = transferRepository.save(transfer);

        // Both legs are written in this transaction: stock is never in flight outside a warehouse.
        appendEntry(item, source, StockMovementType.TRANSFER_OUT, request.quantity(), saved.getId(), request.reason());
        appendEntry(item, destination, StockMovementType.TRANSFER_IN, request.quantity(), saved.getId(), request.reason());

        return stockMapper.toTransferResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public long getBalance(UUID itemId, UUID warehouseId) {
        return ledgerRepository.findBalance(itemId, warehouseId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockBalanceResponse> getBalances(UUID hospitalId, UUID warehouseId) {
        return ledgerRepository.findBalances(hospitalId, warehouseId).stream()
                .map(StockBalanceResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockBalanceResponse> getLowStock(UUID hospitalId) {
        return ledgerRepository.findLowStock(hospitalId).stream()
                .map(StockBalanceResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StockMovementResponse> getMovements(UUID itemId, UUID warehouseId, Pageable pageable) {
        return PageResponse.from(
                ledgerRepository.findMovements(itemId, warehouseId, pageable),
                stockMapper::toMovementResponse);
    }

    /**
     * Appends a ledger row for an internal, already-validated movement.
     */
    private void appendEntry(InventoryItem item, Warehouse warehouse, StockMovementType type,
                             int quantity, UUID referenceId, String notes) {
        StockLedgerEntry entry = new StockLedgerEntry();
        entry.setItem(item);
        entry.setWarehouse(warehouse);
        entry.setMovementType(type);
        entry.setQuantityDelta(type.toDelta(quantity));
        entry.setUnitCost(item.getUnitCost());
        entry.setReferenceType(TRANSFER_REFERENCE);
        entry.setReferenceId(referenceId);
        entry.setNotes(notes);
        entry.setPerformedBy(SecurityUtils.getCurrentUsername());
        ledgerRepository.save(entry);
    }

    /**
     * Rejects an outbound movement that would take the balance below zero.
     *
     * @param delta signed quantity; must be negative
     */
    private void assertSufficientStock(InventoryItem item, Warehouse warehouse, int delta) {
        long available = ledgerRepository.findBalance(item.getId(), warehouse.getId());
        long required = Math.abs((long) delta);
        if (available < required) {
            throw new BadRequestException(
                    "Insufficient stock for %s in %s: available %d, required %d"
                            .formatted(item.getName(), warehouse.getName(), available, required));
        }
    }

    /**
     * Enforces batch and expiry capture for batch-tracked items on inbound movements, and rejects
     * expiry dates already in the past.
     */
    private void validateBatchDetails(InventoryItem item, StockMovementRequest request) {
        boolean inbound = request.movementType().toDelta(request.quantity()) > 0;
        if (inbound && item.isBatchTracked()) {
            if (request.batchNumber() == null || request.batchNumber().isBlank()) {
                throw new BadRequestException("Batch number is required for batch-tracked items");
            }
            if (request.expiryDate() == null) {
                throw new BadRequestException("Expiry date is required for batch-tracked items");
            }
        }
        if (inbound && request.expiryDate() != null && request.expiryDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Cannot receive stock that has already expired");
        }
        if (request.unitCost() != null && request.unitCost().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Unit cost must not be negative");
        }
    }

    private InventoryItem lockItem(UUID itemId) {
        InventoryItem item = itemRepository.findByIdForUpdate(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found"));
        if (!item.isActive()) {
            throw new BadRequestException("Inventory item is inactive");
        }
        return item;
    }

    private Warehouse findWarehouse(UUID warehouseId) {
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found"));
        if (!warehouse.isActive()) {
            throw new BadRequestException("Warehouse is inactive");
        }
        return warehouse;
    }
}
