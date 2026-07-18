package com.medical.health.dto;

import java.time.Instant;
import java.util.UUID;

public record EmrVisitResponse(
        UUID id,
        UUID appointmentId,
        String symptoms,
        String diagnosis,
        String vitals,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
}
