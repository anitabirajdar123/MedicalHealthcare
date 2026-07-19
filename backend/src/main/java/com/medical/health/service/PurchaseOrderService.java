package com.medical.health.service;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.GoodsReceiptRequest;
import com.medical.health.dto.PurchaseOrderRequest;
import com.medical.health.dto.PurchaseOrderResponse;
import com.medical.health.entity.PurchaseOrderStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PurchaseOrderService {

    PurchaseOrderResponse create(PurchaseOrderRequest request);

    PurchaseOrderResponse get(UUID id);

    PageResponse<PurchaseOrderResponse> search(UUID hospitalId, String search, PurchaseOrderStatus status,
                                               UUID supplierId, Pageable pageable);

    /** Moves the order along its lifecycle, rejecting transitions that are not permitted. */
    PurchaseOrderResponse changeStatus(UUID id, PurchaseOrderStatus targetStatus);

    /** Books delivered goods into stock and advances the order's received quantities. */
    PurchaseOrderResponse receiveGoods(UUID id, GoodsReceiptRequest request);
}
