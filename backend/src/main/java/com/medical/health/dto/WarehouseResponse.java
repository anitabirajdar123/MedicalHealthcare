package com.medical.health.dto;

import java.time.Instant;
import java.util.UUID;

public record WarehouseResponse(
        UUID id,
        UUID hospitalId,
        String code,
        String name,
        String location,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
