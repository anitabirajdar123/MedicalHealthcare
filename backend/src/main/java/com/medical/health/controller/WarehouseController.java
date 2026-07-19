package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.common.PageResponse;
import com.medical.health.dto.WarehouseRequest;
import com.medical.health.dto.WarehouseResponse;
import com.medical.health.service.WarehouseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory/warehouses")
@Tag(name = "Inventory - Warehouses", description = "Stock-holding locations")
public class WarehouseController {

    private final WarehouseService warehouseService;

    public WarehouseController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Create a warehouse")
    public ResponseEntity<ApiResponse<WarehouseResponse>> create(@Valid @RequestBody WarehouseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(warehouseService.create(request), "Warehouse created"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Update a warehouse")
    public ResponseEntity<ApiResponse<WarehouseResponse>> update(@PathVariable UUID id,
                                                                 @Valid @RequestBody WarehouseRequest request) {
        return ResponseEntity.ok(ApiResponse.success(warehouseService.update(id, request), "Warehouse updated"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','NURSE','ACCOUNTANT')")
    @Operation(summary = "Fetch a warehouse by id")
    public ResponseEntity<ApiResponse<WarehouseResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(warehouseService.get(id), "Warehouse retrieved"));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','NURSE','ACCOUNTANT')")
    @Operation(summary = "Search warehouses with pagination, filtering and sorting")
    public ResponseEntity<ApiResponse<PageResponse<WarehouseResponse>>> search(
            @RequestParam UUID hospitalId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                warehouseService.search(hospitalId, search, active, pageable), "Warehouses retrieved"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Deactivate a warehouse", description = "Soft delete; ledger history is preserved")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable UUID id) {
        warehouseService.deactivate(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Warehouse deactivated"));
    }
}
