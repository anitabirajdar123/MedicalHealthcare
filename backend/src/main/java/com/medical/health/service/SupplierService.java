package com.medical.health.service;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.SupplierRequest;
import com.medical.health.dto.SupplierResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface SupplierService {

    SupplierResponse create(SupplierRequest request);

    SupplierResponse update(UUID id, SupplierRequest request);

    SupplierResponse get(UUID id);

    PageResponse<SupplierResponse> search(UUID hospitalId, String search, Boolean active, Pageable pageable);

    /** Soft-deletes the supplier so historical purchase orders keep referring to a valid vendor. */
    void deactivate(UUID id);
}
