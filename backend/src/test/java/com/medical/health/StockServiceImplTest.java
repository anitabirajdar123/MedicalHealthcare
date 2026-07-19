package com.medical.health;

import com.medical.health.dto.StockMovementRequest;
import com.medical.health.dto.StockMovementResponse;
import com.medical.health.dto.StockTransferRequest;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.InventoryItem;
import com.medical.health.entity.ItemCategory;
import com.medical.health.entity.StockLedgerEntry;
import com.medical.health.entity.StockMovementType;
import com.medical.health.entity.Warehouse;
import com.medical.health.exception.BadRequestException;
import com.medical.health.mapper.StockMapper;
import com.medical.health.repository.InventoryItemRepository;
import com.medical.health.repository.StockLedgerEntryRepository;
import com.medical.health.repository.StockTransferRepository;
import com.medical.health.repository.WarehouseRepository;
import com.medical.health.service.impl.StockServiceImpl;
import com.medical.health.utils.DocumentNumberGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class StockServiceImplTest {

    @Mock
    private StockLedgerEntryRepository ledgerRepository;
    @Mock
    private StockTransferRepository transferRepository;
    @Mock
    private InventoryItemRepository itemRepository;
    @Mock
    private WarehouseRepository warehouseRepository;
    @Mock
    private StockMapper stockMapper;
    @Mock
    private DocumentNumberGenerator numberGenerator;

    private StockServiceImpl stockService;

    private InventoryItem item;
    private Warehouse warehouse;

    @BeforeEach
    void setUp() {
        stockService = new StockServiceImpl(ledgerRepository, transferRepository, itemRepository,
                warehouseRepository, stockMapper, numberGenerator);

        Hospital hospital = new Hospital();
        hospital.setId(UUID.randomUUID());

        item = new InventoryItem();
        item.setId(UUID.randomUUID());
        item.setName("Surgical Gloves");
        item.setCategory(ItemCategory.CONSUMABLE);
        item.setUnitCost(new BigDecimal("2.50"));
        item.setActive(true);
        item.setHospital(hospital);

        warehouse = new Warehouse();
        warehouse.setId(UUID.randomUUID());
        warehouse.setName("Central Store");
        warehouse.setActive(true);
        warehouse.setHospital(hospital);

        when(itemRepository.findByIdForUpdate(item.getId())).thenReturn(Optional.of(item));
        when(warehouseRepository.findById(warehouse.getId())).thenReturn(Optional.of(warehouse));
        when(ledgerRepository.save(any(StockLedgerEntry.class))).thenAnswer(i -> i.getArgument(0));
        when(stockMapper.toMovementResponse(any(StockLedgerEntry.class))).thenReturn(
                new StockMovementResponse(UUID.randomUUID(), item.getId(), item.getName(), warehouse.getId(),
                        warehouse.getName(), StockMovementType.RECEIPT, 10, BigDecimal.ONE, null, null,
                        null, null, null, "tester", null));
    }

    @Test
    void receiptShouldStorePositiveDelta() {
        stockService.recordMovement(request(StockMovementType.RECEIPT, 10));

        ArgumentCaptor<StockLedgerEntry> captor = ArgumentCaptor.forClass(StockLedgerEntry.class);
        verify(ledgerRepository).save(captor.capture());
        assertEquals(10, captor.getValue().getQuantityDelta());
    }

    @Test
    void issueShouldStoreNegativeDeltaWhenStockIsSufficient() {
        when(ledgerRepository.findBalance(item.getId(), warehouse.getId())).thenReturn(25L);

        stockService.recordMovement(request(StockMovementType.ISSUE, 10));

        ArgumentCaptor<StockLedgerEntry> captor = ArgumentCaptor.forClass(StockLedgerEntry.class);
        verify(ledgerRepository).save(captor.capture());
        assertEquals(-10, captor.getValue().getQuantityDelta());
    }

    @Test
    void issueShouldBeRejectedWhenStockIsInsufficient() {
        when(ledgerRepository.findBalance(item.getId(), warehouse.getId())).thenReturn(3L);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> stockService.recordMovement(request(StockMovementType.ISSUE, 10)));

        assertTrue(ex.getMessage().contains("Insufficient stock"));
        verify(ledgerRepository, never()).save(any(StockLedgerEntry.class));
    }

    @Test
    void issueShouldBeRejectedWhenNoStockHasEverBeenRecorded() {
        when(ledgerRepository.findBalance(item.getId(), warehouse.getId())).thenReturn(0L);

        assertThrows(BadRequestException.class,
                () -> stockService.recordMovement(request(StockMovementType.ISSUE, 1)));
    }

    @Test
    void zeroQuantityShouldBeRejected() {
        assertThrows(BadRequestException.class,
                () -> stockService.recordMovement(request(StockMovementType.ADJUSTMENT, 0)));
    }

    @Test
    void negativeAdjustmentShouldKeepItsSign() {
        when(ledgerRepository.findBalance(item.getId(), warehouse.getId())).thenReturn(50L);

        stockService.recordMovement(request(StockMovementType.ADJUSTMENT, -5));

        ArgumentCaptor<StockLedgerEntry> captor = ArgumentCaptor.forClass(StockLedgerEntry.class);
        verify(ledgerRepository).save(captor.capture());
        assertEquals(-5, captor.getValue().getQuantityDelta());
    }

    @Test
    void batchTrackedReceiptShouldRequireBatchNumber() {
        item.setBatchTracked(true);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> stockService.recordMovement(new StockMovementRequest(
                        item.getId(), warehouse.getId(), StockMovementType.RECEIPT, 5,
                        null, null, LocalDate.now().plusYears(1), null)));

        assertTrue(ex.getMessage().contains("Batch number"));
    }

    @Test
    void expiredStockShouldBeRejectedOnReceipt() {
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> stockService.recordMovement(new StockMovementRequest(
                        item.getId(), warehouse.getId(), StockMovementType.RECEIPT, 5,
                        null, "BATCH-1", LocalDate.now().minusDays(1), null)));

        assertTrue(ex.getMessage().contains("expired"));
    }

    @Test
    void inactiveItemShouldBeRejected() {
        item.setActive(false);

        assertThrows(BadRequestException.class,
                () -> stockService.recordMovement(request(StockMovementType.RECEIPT, 5)));
    }

    @Test
    void transferToTheSameWarehouseShouldBeRejected() {
        StockTransferRequest request = new StockTransferRequest(
                item.getId(), warehouse.getId(), warehouse.getId(), 5, "typo");

        assertThrows(BadRequestException.class, () -> stockService.transfer(request));
    }

    @Test
    void transferShouldWriteBothLedgerLegs() {
        Warehouse destination = new Warehouse();
        destination.setId(UUID.randomUUID());
        destination.setName("Ward Store");
        destination.setActive(true);
        when(warehouseRepository.findById(destination.getId())).thenReturn(Optional.of(destination));
        when(ledgerRepository.findBalance(item.getId(), warehouse.getId())).thenReturn(40L);
        when(numberGenerator.generate(any(), any())).thenReturn("TRF-20260719-ABC123");
        when(transferRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        stockService.transfer(new StockTransferRequest(
                item.getId(), warehouse.getId(), destination.getId(), 10, "ward resupply"));

        // One TRANSFER_OUT and one TRANSFER_IN, written in the same transaction.
        verify(ledgerRepository, org.mockito.Mockito.times(2)).save(any(StockLedgerEntry.class));
    }

    @Test
    void transferShouldBeRejectedWhenSourceStockIsInsufficient() {
        Warehouse destination = new Warehouse();
        destination.setId(UUID.randomUUID());
        destination.setName("Ward Store");
        destination.setActive(true);
        when(warehouseRepository.findById(destination.getId())).thenReturn(Optional.of(destination));
        when(ledgerRepository.findBalance(item.getId(), warehouse.getId())).thenReturn(2L);

        assertThrows(BadRequestException.class, () -> stockService.transfer(new StockTransferRequest(
                item.getId(), warehouse.getId(), destination.getId(), 10, "ward resupply")));

        verify(ledgerRepository, never()).save(any(StockLedgerEntry.class));
    }

    private StockMovementRequest request(StockMovementType type, int quantity) {
        return new StockMovementRequest(item.getId(), warehouse.getId(), type, quantity,
                null, null, null, "test movement");
    }
}
