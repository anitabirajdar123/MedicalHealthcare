package com.medical.health.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

public record AppointmentResponse(
        UUID id,
        UUID patientId,
        UUID doctorId,
        LocalDateTime appointmentTime,
        String status,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
}
