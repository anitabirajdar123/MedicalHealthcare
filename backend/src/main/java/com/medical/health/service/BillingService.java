package com.medical.health.service;

import com.medical.health.dto.BillingRequest;
import com.medical.health.dto.BillingResponse;

import java.util.List;
import java.util.UUID;

public interface BillingService {
    BillingResponse createBilling(BillingRequest request);
    List<BillingResponse> getAllBillings();
    BillingResponse getBilling(UUID id);
    BillingResponse updateBilling(UUID id, BillingRequest request);
    void deleteBilling(UUID id);
}
