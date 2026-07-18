package com.medical.health.dto;

import java.time.Instant;
import java.util.UUID;

public record DoctorResponse(
        UUID id,
        String doctorNumber,
        String firstName,
        String lastName,
        String qualification,
        String specialization,
        Integer experienceYears,
        Double consultationFee,
        boolean active,
        UUID departmentId,
        Instant createdAt,
        Instant updatedAt
) {
}
