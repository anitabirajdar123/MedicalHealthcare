package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.common.PageResponse;
import com.medical.health.dto.SupplierRequest;
import com.medical.health.dto.SupplierResponse;
import com.medical.health.service.SupplierService;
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
@RequestMapping("/api/v1/inventory/suppliers")
@Tag(name = "Inventory - Suppliers", description = "Vendor master data")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Create a supplier")
    public ResponseEntity<ApiResponse<SupplierResponse>> create(@Valid @RequestBody SupplierRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(supplierService.create(request), "Supplier created"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Update a supplier")
    public ResponseEntity<ApiResponse<SupplierResponse>> update(@PathVariable UUID id,
                                                                @Valid @RequestBody SupplierRequest request) {
        return ResponseEntity.ok(ApiResponse.success(supplierService.update(id, request), "Supplier updated"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','ACCOUNTANT')")
    @Operation(summary = "Fetch a supplier by id")
    public ResponseEntity<ApiResponse<SupplierResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(supplierService.get(id), "Supplier retrieved"));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','ACCOUNTANT')")
    @Operation(summary = "Search suppliers with pagination, filtering and sorting")
    public ResponseEntity<ApiResponse<PageResponse<SupplierResponse>>> search(
            @RequestParam UUID hospitalId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                supplierService.search(hospitalId, search, active, pageable), "Suppliers retrieved"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Deactivate a supplier", description = "Soft delete; purchase order history is preserved")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable UUID id) {
        supplierService.deactivate(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Supplier deactivated"));
    }
}
