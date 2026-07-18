package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.dto.EmrVisitRequest;
import com.medical.health.dto.EmrVisitResponse;
import com.medical.health.service.EmrService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/emr")
public class EmrController {

    private final EmrService emrService;

    public EmrController(EmrService emrService) {
        this.emrService = emrService;
    }

    @PostMapping("/visits")
    public ResponseEntity<ApiResponse<EmrVisitResponse>> createVisit(@Valid @RequestBody EmrVisitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(emrService.createVisit(request), "EMR visit recorded successfully"));
    }
}
