package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.dto.IpdAdmissionRequest;
import com.medical.health.dto.IpdAdmissionResponse;
import com.medical.health.service.IpdService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ipd")
public class IpdController {

    private final IpdService ipdService;

    public IpdController(IpdService ipdService) {
        this.ipdService = ipdService;
    }

    @PostMapping("/admissions")
    public ResponseEntity<ApiResponse<IpdAdmissionResponse>> createAdmission(@Valid @RequestBody IpdAdmissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(ipdService.createAdmission(request), "IPD admission created successfully"));
    }
}
