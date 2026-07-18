package com.medical.health.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record IpdAdmissionResponse(
        UUID id,
        UUID patientId,
        String ward,
        String bedNumber,
        LocalDate admissionDate,
        String status,
        Instant createdAt,
        Instant updatedAt
) {
}
