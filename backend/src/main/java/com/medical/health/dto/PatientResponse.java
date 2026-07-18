package com.medical.health.dto;

import java.time.Instant;
import java.util.UUID;

public record PatientResponse(
        UUID id,
        String patientNumber,
        String firstName,
        String lastName,
        String dateOfBirth,
        String gender,
        String bloodGroup,
        String phone,
        String email,
        String address,
        String emergencyContactName,
        String emergencyContactPhone,
        String insuranceNumber,
        String allergies,
        String medicalHistory,
        boolean active,
        UUID hospitalId,
        Instant createdAt,
        Instant updatedAt
) {
}
