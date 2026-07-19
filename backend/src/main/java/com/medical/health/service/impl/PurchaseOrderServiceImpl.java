package com.medical.health.service.impl;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.GoodsReceiptRequest;
import com.medical.health.dto.PurchaseOrderLineRequest;
import com.medical.health.dto.PurchaseOrderRequest;
import com.medical.health.dto.PurchaseOrderResponse;
import com.medical.health.dto.StockMovementRequest;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.InventoryItem;
import com.medical.health.entity.PurchaseOrder;
import com.medical.health.entity.PurchaseOrderLine;
import com.medical.health.entity.PurchaseOrderStatus;
import com.medical.health.entity.StockMovementType;
import com.medical.health.entity.Supplier;
import com.medical.health.entity.Warehouse;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.mapper.PurchaseOrderMapper;
import com.medical.health.repository.HospitalRepository;
import com.medical.health.repository.InventoryItemRepository;
import com.medical.health.repository.PurchaseOrderRepository;
import com.medical.health.repository.SupplierRepository;
import com.medical.health.repository.WarehouseRepository;
import com.medical.health.service.PurchaseOrderService;
import com.medical.health.service.StockService;
import com.medical.health.utils.DocumentNumberGenerator;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class PurchaseOrderServiceImpl implements PurchaseOrderService {

    private static final String ORDER_PREFIX = "PO";
    private static final String ORDER_REFERENCE = "PURCHASE_ORDER";

    /**
     * Permitted manual status transitions. Receiving stock is what moves an order to
     * {@code PARTIALLY_RECEIVED} or {@code RECEIVED}, so those are not reachable by hand.
     */
    private static final Map<PurchaseOrderStatus, Set<PurchaseOrderStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(Map.of(
                    PurchaseOrderStatus.DRAFT, Set.of(PurchaseOrderStatus.SUBMITTED, PurchaseOrderStatus.CANCELLED),
                    PurchaseOrderStatus.SUBMITTED, Set.of(PurchaseOrderStatus.APPROVED, PurchaseOrderStatus.CANCELLED),
                    PurchaseOrderStatus.APPROVED, Set.of(PurchaseOrderStatus.CANCELLED),
                    PurchaseOrderStatus.PARTIALLY_RECEIVED, Set.of(),
                    PurchaseOrderStatus.RECEIVED, Set.of(),
                    PurchaseOrderStatus.CANCELLED, Set.of()));

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final HospitalRepository hospitalRepository;
    private final SupplierRepository supplierRepository;
    private final WarehouseRepository warehouseRepository;
    private final InventoryItemRepository itemRepository;
    private final PurchaseOrderMapper purchaseOrderMapper;
    private final StockService stockService;
    private final DocumentNumberGenerator numberGenerator;

    public PurchaseOrderServiceImpl(PurchaseOrderRepository purchaseOrderRepository,
                                    HospitalRepository hospitalRepository,
                                    SupplierRepository supplierRepository,
                                    WarehouseRepository warehouseRepository,
                                    InventoryItemRepository itemRepository,
                                    PurchaseOrderMapper purchaseOrderMapper,
                                    StockService stockService,
                                    DocumentNumberGenerator numberGenerator) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.hospitalRepository = hospitalRepository;
        this.supplierRepository = supplierRepository;
        this.warehouseRepository = warehouseRepository;
        this.itemRepository = itemRepository;
        this.purchaseOrderMapper = purchaseOrderMapper;
        this.stockService = stockService;
        this.numberGenerator = numberGenerator;
    }

    @Override
    public PurchaseOrderResponse create(PurchaseOrderRequest request) {
        Hospital hospital = hospitalRepository.findById(request.hospitalId())
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));
        Supplier supplier = supplierRepository.findById(request.supplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));
        Warehouse warehouse = warehouseRepository.findById(request.warehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found"));

        assertBelongsToHospital(supplier.getHospital().getId(), hospital.getId(), "Supplier");
        assertBelongsToHospital(warehouse.getHospital().getId(), hospital.getId(), "Warehouse");

        PurchaseOrder order = new PurchaseOrder();
        order.setHospital(hospital);
        order.setSupplier(supplier);
        order.setWarehouse(warehouse);
        order.setOrderNumber(numberGenerator.generate(
                ORDER_PREFIX, purchaseOrderRepository::existsByOrderNumberIgnoreCase));
        order.setOrderDate(request.orderDate());
        order.setExpectedDeliveryDate(request.expectedDeliveryDate());
        order.setNotes(request.notes());
        order.setStatus(PurchaseOrderStatus.DRAFT);

        for (PurchaseOrderLineRequest lineRequest : request.lines()) {
            order.addLine(buildLine(lineRequest, hospital.getId()));
        }
        order.setTotalAmount(calculateTotal(order.getLines()));

        return toResponse(purchaseOrderRepository.save(order));
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseOrderResponse get(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PurchaseOrderResponse> search(UUID hospitalId, String search, PurchaseOrderStatus status,
                                                      UUID supplierId, Pageable pageable) {
        return PageResponse.from(
                purchaseOrderRepository.search(hospitalId, search, status, supplierId, pageable),
                this::toResponse);
    }

    @Override
    public PurchaseOrderResponse changeStatus(UUID id, PurchaseOrderStatus targetStatus) {
        PurchaseOrder order = findOrThrow(id);
        Set<PurchaseOrderStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(order.getStatus(), Set.of());
        if (!allowed.contains(targetStatus)) {
            throw new BadRequestException(
                    "Cannot change purchase order status from %s to %s".formatted(order.getStatus(), targetStatus));
        }
        order.setStatus(targetStatus);
        order.setUpdatedAt(Instant.now());
        return toResponse(purchaseOrderRepository.save(order));
    }

    @Override
    public PurchaseOrderResponse receiveGoods(UUID id, GoodsReceiptRequest request) {
        PurchaseOrder order = findOrThrow(id);
        if (order.getStatus() != PurchaseOrderStatus.APPROVED
                && order.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new BadRequestException(
                    "Goods can only be received against an approved order, current status is %s"
                            .formatted(order.getStatus()));
        }

        for (GoodsReceiptRequest.ReceiptLine receipt : request.lines()) {
            PurchaseOrderLine line = findLine(order, receipt.lineId());
            if (receipt.quantityReceived() > line.getOutstandingQuantity()) {
                throw new BadRequestException(
                        "Received quantity %d exceeds outstanding quantity %d for item %s"
                                .formatted(receipt.quantityReceived(), line.getOutstandingQuantity(),
                                        line.getItem().getName()));
            }

            // Stock is only ever created through StockService, keeping ledger rules in one place.
            stockService.recordMovement(new StockMovementRequest(
                            line.getItem().getId(),
                            order.getWarehouse().getId(),
                            StockMovementType.RECEIPT,
                            receipt.quantityReceived(),
                            line.getUnitPrice(),
                            receipt.batchNumber(),
                            receipt.expiryDate(),
                            "Goods receipt for %s".formatted(order.getOrderNumber())),
                    ORDER_REFERENCE, order.getId());

            line.setQuantityReceived(line.getQuantityReceived() + receipt.quantityReceived());
        }

        order.setStatus(isFullyReceived(order) ? PurchaseOrderStatus.RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED);
        order.setUpdatedAt(Instant.now());

        return toResponse(purchaseOrderRepository.save(order));
    }

    private PurchaseOrderLine buildLine(PurchaseOrderLineRequest request, UUID hospitalId) {
        InventoryItem item = itemRepository.findById(request.itemId())
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found"));
        assertBelongsToHospital(item.getHospital().getId(), hospitalId, "Inventory item");
        if (!item.isActive()) {
            throw new BadRequestException("Cannot order an inactive item: %s".formatted(item.getName()));
        }

        PurchaseOrderLine line = new PurchaseOrderLine();
        line.setItem(item);
        line.setQuantityOrdered(request.quantityOrdered());
        line.setUnitPrice(request.unitPrice());
        line.recalculateLineTotal();
        return line;
    }

    private PurchaseOrderLine findLine(PurchaseOrder order, UUID lineId) {
        return order.getLines().stream()
                .filter(line -> line.getId().equals(lineId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Purchase order line not found on order %s".formatted(order.getOrderNumber())));
    }

    private boolean isFullyReceived(PurchaseOrder order) {
        return order.getLines().stream().allMatch(line -> line.getOutstandingQuantity() == 0);
    }

    private BigDecimal calculateTotal(List<PurchaseOrderLine> lines) {
        return lines.stream()
                .map(PurchaseOrderLine::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void assertBelongsToHospital(UUID actualHospitalId, UUID expectedHospitalId, String label) {
        if (!actualHospitalId.equals(expectedHospitalId)) {
            throw new BadRequestException("%s does not belong to the specified hospital".formatted(label));
        }
    }

    private PurchaseOrder findOrThrow(UUID id) {
        return purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found"));
    }

    private PurchaseOrderResponse toResponse(PurchaseOrder order) {
        return purchaseOrderMapper.toResponse(order);
    }
}
