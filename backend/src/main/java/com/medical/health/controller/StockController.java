package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.common.PageResponse;
import com.medical.health.dto.StockBalanceResponse;
import com.medical.health.dto.StockMovementRequest;
import com.medical.health.dto.StockMovementResponse;
import com.medical.health.dto.StockTransferRequest;
import com.medical.health.dto.StockTransferResponse;
import com.medical.health.service.StockService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory/stock")
@Tag(name = "Inventory - Stock", description = "Stock movements, balances and transfers")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @PostMapping("/movements")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','NURSE')")
    @Operation(summary = "Record a stock movement",
            description = "Issue, damage, return or adjustment. Quantity is absolute except for ADJUSTMENT, which is signed.")
    public ResponseEntity<ApiResponse<StockMovementResponse>> recordMovement(
            @Valid @RequestBody StockMovementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(stockService.recordMovement(request), "Stock movement recorded"));
    }

    @PostMapping("/transfers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST')")
    @Operation(summary = "Transfer stock between warehouses")
    public ResponseEntity<ApiResponse<StockTransferResponse>> transfer(
            @Valid @RequestBody StockTransferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(stockService.transfer(request), "Stock transferred"));
    }

    @GetMapping("/balance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','NURSE','LAB_TECHNICIAN','ACCOUNTANT')")
    @Operation(summary = "Current on-hand quantity for an item in a warehouse")
    public ResponseEntity<ApiResponse<Long>> getBalance(@RequestParam UUID itemId, @RequestParam UUID warehouseId) {
        return ResponseEntity.ok(ApiResponse.success(
                stockService.getBalance(itemId, warehouseId), "Stock balance retrieved"));
    }

    @GetMapping("/balances")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','NURSE','LAB_TECHNICIAN','ACCOUNTANT')")
    @Operation(summary = "Balances across items, optionally narrowed to one warehouse")
    public ResponseEntity<ApiResponse<List<StockBalanceResponse>>> getBalances(
            @RequestParam UUID hospitalId,
            @RequestParam(required = false) UUID warehouseId) {
        return ResponseEntity.ok(ApiResponse.success(
                stockService.getBalances(hospitalId, warehouseId), "Stock balances retrieved"));
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','ACCOUNTANT')")
    @Operation(summary = "Items at or below their reorder level")
    public ResponseEntity<ApiResponse<List<StockBalanceResponse>>> getLowStock(@RequestParam UUID hospitalId) {
        return ResponseEntity.ok(ApiResponse.success(
                stockService.getLowStock(hospitalId), "Low stock items retrieved"));
    }

    @GetMapping("/movements")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','ACCOUNTANT')")
    @Operation(summary = "Movement history for an item, newest first")
    public ResponseEntity<ApiResponse<PageResponse<StockMovementResponse>>> getMovements(
            @RequestParam UUID itemId,
            @RequestParam(required = false) UUID warehouseId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                stockService.getMovements(itemId, warehouseId, pageable), "Stock movements retrieved"));
    }
}
