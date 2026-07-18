package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.dto.AppointmentRequest;
import com.medical.health.dto.AppointmentResponse;
import com.medical.health.dto.AppointmentRescheduleRequest;
import com.medical.health.dto.AppointmentStatusRequest;
import com.medical.health.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AppointmentResponse>> createAppointment(@Valid @RequestBody AppointmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(appointmentService.createAppointment(request), "Appointment created successfully"));
    }

    @PutMapping("/{appointmentId}/reschedule")
    public ResponseEntity<ApiResponse<AppointmentResponse>> rescheduleAppointment(
            @PathVariable UUID appointmentId,
            @Valid @RequestBody AppointmentRescheduleRequest request) {
        return ResponseEntity.ok(ApiResponse.success(appointmentService.rescheduleAppointment(appointmentId, request), "Appointment rescheduled successfully"));
    }

    @PutMapping("/{appointmentId}/status")
    public ResponseEntity<ApiResponse<AppointmentResponse>> updateAppointmentStatus(
            @PathVariable UUID appointmentId,
            @Valid @RequestBody AppointmentStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.success(appointmentService.updateAppointmentStatus(appointmentId, request), "Appointment status updated"));
    }

    @DeleteMapping("/{appointmentId}")
    public ResponseEntity<ApiResponse<Void>> cancelAppointment(@PathVariable UUID appointmentId) {
        appointmentService.cancelAppointment(appointmentId);
        return ResponseEntity.ok(ApiResponse.success(null, "Appointment cancelled successfully"));
    }
}
