package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.dto.LabOrderRequest;
import com.medical.health.dto.LabOrderResponse;
import com.medical.health.service.LabService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/lab")
public class LabController {

    private final LabService labService;

    public LabController(LabService labService) {
        this.labService = labService;
    }

    @PostMapping("/orders")
    public ResponseEntity<ApiResponse<LabOrderResponse>> createOrder(@Valid @RequestBody LabOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(labService.createOrder(request), "Lab order created successfully"));
    }
}
