package com.medical.health.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

public record AppointmentRequest(
        @NotNull(message = "Patient id is required") UUID patientId,
        @NotNull(message = "Doctor id is required") UUID doctorId,
        @NotNull(message = "Appointment time is required") LocalDateTime appointmentTime,
        String status,
        String notes
) {
}
