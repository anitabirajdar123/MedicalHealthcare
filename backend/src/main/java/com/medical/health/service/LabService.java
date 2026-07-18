package com.medical.health.service;

import com.medical.health.dto.LabOrderRequest;
import com.medical.health.dto.LabOrderResponse;

public interface LabService {
    LabOrderResponse createOrder(LabOrderRequest request);
}
