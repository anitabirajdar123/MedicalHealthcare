package com.medical.health.service;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.InventoryItemRequest;
import com.medical.health.dto.InventoryItemResponse;
import com.medical.health.entity.ItemCategory;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface InventoryItemService {

    InventoryItemResponse create(InventoryItemRequest request);

    InventoryItemResponse update(UUID id, InventoryItemRequest request);

    InventoryItemResponse get(UUID id);

    PageResponse<InventoryItemResponse> search(UUID hospitalId, String search, ItemCategory category,
                                               Boolean active, Pageable pageable);

    /** Soft-deletes the item so the stock ledger keeps referring to a valid article. */
    void deactivate(UUID id);
}
