package com.medical.health.dto;

import java.time.Instant;
import java.util.UUID;

public record LabOrderResponse(
        UUID id,
        UUID patientId,
        String testName,
        String status,
        String result,
        Instant createdAt,
        Instant updatedAt
) {
}
