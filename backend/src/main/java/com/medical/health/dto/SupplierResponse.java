package com.medical.health.dto;

import java.time.Instant;
import java.util.UUID;

public record SupplierResponse(
        UUID id,
        UUID hospitalId,
        String code,
        String name,
        String contactPerson,
        String phone,
        String email,
        String address,
        String gstNumber,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
