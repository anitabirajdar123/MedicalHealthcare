package com.medical.health.dto;

import java.time.Instant;
import java.util.UUID;

public record OpdEncounterResponse(
        UUID id,
        UUID appointmentId,
        String notes,
        String prescription,
        Double billingAmount,
        Instant createdAt,
        Instant updatedAt
) {
}
