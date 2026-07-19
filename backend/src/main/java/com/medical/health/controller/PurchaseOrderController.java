package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.common.PageResponse;
import com.medical.health.dto.GoodsReceiptRequest;
import com.medical.health.dto.PurchaseOrderRequest;
import com.medical.health.dto.PurchaseOrderResponse;
import com.medical.health.entity.PurchaseOrderStatus;
import com.medical.health.service.PurchaseOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory/purchase-orders")
@Tag(name = "Inventory - Purchase Orders", description = "Procurement and goods receipt")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    public PurchaseOrderController(PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST')")
    @Operation(summary = "Raise a purchase order in DRAFT status")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> create(@Valid @RequestBody PurchaseOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(purchaseOrderService.create(request), "Purchase order created"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','ACCOUNTANT')")
    @Operation(summary = "Fetch a purchase order by id")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(purchaseOrderService.get(id), "Purchase order retrieved"));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','ACCOUNTANT')")
    @Operation(summary = "Search purchase orders by number, status and supplier")
    public ResponseEntity<ApiResponse<PageResponse<PurchaseOrderResponse>>> search(
            @RequestParam UUID hospitalId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) PurchaseOrderStatus status,
            @RequestParam(required = false) UUID supplierId,
            @PageableDefault(size = 20, sort = "orderDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                purchaseOrderService.search(hospitalId, search, status, supplierId, pageable),
                "Purchase orders retrieved"));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Advance a purchase order through its lifecycle",
            description = "Permitted transitions only. RECEIVED and PARTIALLY_RECEIVED are reached by receiving goods, not by this endpoint.")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> changeStatus(@PathVariable UUID id,
                                                                           @RequestParam PurchaseOrderStatus status) {
        return ResponseEntity.ok(ApiResponse.success(
                purchaseOrderService.changeStatus(id, status), "Purchase order status updated"));
    }

    @PostMapping("/{id}/receipts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST')")
    @Operation(summary = "Receive goods against an approved purchase order",
            description = "Books stock into the order's warehouse and advances received quantities. Supports partial delivery.")
    public ResponseEntity<ApiResponse<PurchaseOrderResponse>> receiveGoods(@PathVariable UUID id,
                                                                           @Valid @RequestBody GoodsReceiptRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                purchaseOrderService.receiveGoods(id, request), "Goods received"));
    }
}
