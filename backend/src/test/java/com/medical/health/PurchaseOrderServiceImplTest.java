package com.medical.health;

import com.medical.health.dto.GoodsReceiptRequest;
import com.medical.health.dto.StockMovementRequest;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.InventoryItem;
import com.medical.health.entity.PurchaseOrder;
import com.medical.health.entity.PurchaseOrderLine;
import com.medical.health.entity.PurchaseOrderStatus;
import com.medical.health.entity.Supplier;
import com.medical.health.entity.Warehouse;
import com.medical.health.exception.BadRequestException;
import com.medical.health.mapper.PurchaseOrderMapper;
import com.medical.health.repository.HospitalRepository;
import com.medical.health.repository.InventoryItemRepository;
import com.medical.health.repository.PurchaseOrderRepository;
import com.medical.health.repository.SupplierRepository;
import com.medical.health.repository.WarehouseRepository;
import com.medical.health.service.StockService;
import com.medical.health.service.impl.PurchaseOrderServiceImpl;
import com.medical.health.utils.DocumentNumberGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PurchaseOrderServiceImplTest {

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;
    @Mock
    private HospitalRepository hospitalRepository;
    @Mock
    private SupplierRepository supplierRepository;
    @Mock
    private WarehouseRepository warehouseRepository;
    @Mock
    private InventoryItemRepository itemRepository;
    @Mock
    private PurchaseOrderMapper purchaseOrderMapper;
    @Mock
    private StockService stockService;
    @Mock
    private DocumentNumberGenerator numberGenerator;

    private PurchaseOrderServiceImpl purchaseOrderService;

    private PurchaseOrder order;
    private PurchaseOrderLine line;

    @BeforeEach
    void setUp() {
        purchaseOrderService = new PurchaseOrderServiceImpl(purchaseOrderRepository, hospitalRepository,
                supplierRepository, warehouseRepository, itemRepository, purchaseOrderMapper, stockService,
                numberGenerator);

        Hospital hospital = new Hospital();
        hospital.setId(UUID.randomUUID());

        Supplier supplier = new Supplier();
        supplier.setId(UUID.randomUUID());
        supplier.setHospital(hospital);

        Warehouse warehouse = new Warehouse();
        warehouse.setId(UUID.randomUUID());
        warehouse.setHospital(hospital);

        InventoryItem item = new InventoryItem();
        item.setId(UUID.randomUUID());
        item.setName("Syringe 5ml");
        item.setActive(true);
        item.setHospital(hospital);

        line = new PurchaseOrderLine();
        line.setId(UUID.randomUUID());
        line.setItem(item);
        line.setQuantityOrdered(100);
        line.setQuantityReceived(0);
        line.setUnitPrice(new BigDecimal("1.20"));
        line.recalculateLineTotal();

        order = new PurchaseOrder();
        order.setId(UUID.randomUUID());
        order.setOrderNumber("PO-20260719-ABC123");
        order.setHospital(hospital);
        order.setSupplier(supplier);
        order.setWarehouse(warehouse);
        order.setStatus(PurchaseOrderStatus.APPROVED);
        order.setOrderDate(LocalDate.now());
        order.addLine(line);

        when(purchaseOrderRepository.findById(order.getId())).thenReturn(Optional.of(order));
        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void fullReceiptShouldMarkOrderReceived() {
        purchaseOrderService.receiveGoods(order.getId(), receipt(100));

        assertEquals(PurchaseOrderStatus.RECEIVED, order.getStatus());
        assertEquals(100, line.getQuantityReceived());
        verify(stockService).recordMovement(any(StockMovementRequest.class), eq("PURCHASE_ORDER"), eq(order.getId()));
    }

    @Test
    void partialReceiptShouldMarkOrderPartiallyReceived() {
        purchaseOrderService.receiveGoods(order.getId(), receipt(40));

        assertEquals(PurchaseOrderStatus.PARTIALLY_RECEIVED, order.getStatus());
        assertEquals(60, line.getOutstandingQuantity());
    }

    @Test
    void receivingMoreThanOutstandingShouldBeRejected() {
        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> purchaseOrderService.receiveGoods(order.getId(), receipt(101)));

        assertTrue(ex.getMessage().contains("exceeds outstanding"));
        verify(stockService, never()).recordMovement(any(), any(), any());
    }

    @Test
    void secondReceiptMayNotExceedRemainingQuantity() {
        purchaseOrderService.receiveGoods(order.getId(), receipt(60));

        assertThrows(BadRequestException.class,
                () -> purchaseOrderService.receiveGoods(order.getId(), receipt(41)));
    }

    @Test
    void receivingAgainstADraftOrderShouldBeRejected() {
        order.setStatus(PurchaseOrderStatus.DRAFT);

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> purchaseOrderService.receiveGoods(order.getId(), receipt(10)));

        assertTrue(ex.getMessage().contains("approved order"));
    }

    @Test
    void allowedStatusTransitionShouldSucceed() {
        order.setStatus(PurchaseOrderStatus.DRAFT);

        purchaseOrderService.changeStatus(order.getId(), PurchaseOrderStatus.SUBMITTED);

        assertEquals(PurchaseOrderStatus.SUBMITTED, order.getStatus());
    }

    @Test
    void illegalStatusTransitionShouldBeRejected() {
        order.setStatus(PurchaseOrderStatus.DRAFT);

        assertThrows(BadRequestException.class,
                () -> purchaseOrderService.changeStatus(order.getId(), PurchaseOrderStatus.APPROVED));
    }

    @Test
    void receivedStatusMayNotBeSetManually() {
        assertThrows(BadRequestException.class,
                () -> purchaseOrderService.changeStatus(order.getId(), PurchaseOrderStatus.RECEIVED));
    }

    @Test
    void cancelledOrderIsTerminal() {
        order.setStatus(PurchaseOrderStatus.CANCELLED);

        assertThrows(BadRequestException.class,
                () -> purchaseOrderService.changeStatus(order.getId(), PurchaseOrderStatus.APPROVED));
    }

    private GoodsReceiptRequest receipt(int quantity) {
        return new GoodsReceiptRequest(List.of(
                new GoodsReceiptRequest.ReceiptLine(line.getId(), quantity, "BATCH-1", LocalDate.now().plusYears(1))));
    }
}
