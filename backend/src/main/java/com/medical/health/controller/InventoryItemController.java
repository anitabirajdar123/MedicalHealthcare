package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.common.PageResponse;
import com.medical.health.dto.InventoryItemRequest;
import com.medical.health.dto.InventoryItemResponse;
import com.medical.health.entity.ItemCategory;
import com.medical.health.service.InventoryItemService;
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
@RequestMapping("/api/v1/inventory/items")
@Tag(name = "Inventory - Items", description = "Equipment and consumable master data")
public class InventoryItemController {

    private final InventoryItemService itemService;

    public InventoryItemController(InventoryItemService itemService) {
        this.itemService = itemService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST')")
    @Operation(summary = "Create an inventory item")
    public ResponseEntity<ApiResponse<InventoryItemResponse>> create(@Valid @RequestBody InventoryItemRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(itemService.create(request), "Inventory item created"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST')")
    @Operation(summary = "Update an inventory item")
    public ResponseEntity<ApiResponse<InventoryItemResponse>> update(@PathVariable UUID id,
                                                                     @Valid @RequestBody InventoryItemRequest request) {
        return ResponseEntity.ok(ApiResponse.success(itemService.update(id, request), "Inventory item updated"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','NURSE','LAB_TECHNICIAN','ACCOUNTANT')")
    @Operation(summary = "Fetch an inventory item by id")
    public ResponseEntity<ApiResponse<InventoryItemResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(itemService.get(id), "Inventory item retrieved"));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','PHARMACIST','NURSE','LAB_TECHNICIAN','ACCOUNTANT')")
    @Operation(summary = "Search inventory items by name or code, filtered by category and status")
    public ResponseEntity<ApiResponse<PageResponse<InventoryItemResponse>>> search(
            @RequestParam UUID hospitalId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ItemCategory category,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "name", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                itemService.search(hospitalId, search, category, active, pageable), "Inventory items retrieved"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Deactivate an inventory item", description = "Soft delete; ledger history is preserved")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable UUID id) {
        itemService.deactivate(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Inventory item deactivated"));
    }
}
