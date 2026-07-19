package com.medical.health.service;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.WarehouseRequest;
import com.medical.health.dto.WarehouseResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface WarehouseService {

    WarehouseResponse create(WarehouseRequest request);

    WarehouseResponse update(UUID id, WarehouseRequest request);

    WarehouseResponse get(UUID id);

    PageResponse<WarehouseResponse> search(UUID hospitalId, String search, Boolean active, Pageable pageable);

    /** Soft-deletes the warehouse so the stock ledger keeps referring to a valid location. */
    void deactivate(UUID id);
}
