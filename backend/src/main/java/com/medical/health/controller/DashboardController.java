package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.dto.dashboard.DashboardResponse;
import com.medical.health.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dashboard")
@Tag(name = "Dashboard", description = "Role-tailored operational overview with KPIs and charts")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','DOCTOR','RECEPTIONIST','NURSE','PHARMACIST','LAB_TECHNICIAN','ACCOUNTANT')")
    @Operation(summary = "Dashboard for the current user",
            description = "Widgets are chosen by the caller's highest-priority role. Figures are cached briefly; "
                    + "see generatedAt for when they were computed.")
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboard(
            @RequestParam(required = false) UUID hospitalId,
            @RequestParam(required = false) UUID doctorId) {
        return ResponseEntity.ok(ApiResponse.success(
                dashboardService.getDashboard(hospitalId, doctorId), "Dashboard retrieved"));
    }
}
