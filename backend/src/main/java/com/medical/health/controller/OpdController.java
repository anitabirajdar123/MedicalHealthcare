package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.dto.OpdEncounterRequest;
import com.medical.health.dto.OpdEncounterResponse;
import com.medical.health.service.OpdService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/opd")
public class OpdController {

    private final OpdService opdService;

    public OpdController(OpdService opdService) {
        this.opdService = opdService;
    }

    @PostMapping("/encounters")
    public ResponseEntity<ApiResponse<OpdEncounterResponse>> createEncounter(@Valid @RequestBody OpdEncounterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(opdService.createEncounter(request), "OPD encounter recorded successfully"));
    }
}
