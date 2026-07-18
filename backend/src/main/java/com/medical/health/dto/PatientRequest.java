package com.medical.health.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record PatientRequest(
        @NotBlank(message = "Patient number is required") String patientNumber,
        @NotBlank(message = "First name is required") String firstName,
        @NotBlank(message = "Last name is required") String lastName,
        String dateOfBirth,
        String gender,
        String bloodGroup,
        String phone,
        @Email(message = "Email should be valid") String email,
        String address,
        String emergencyContactName,
        String emergencyContactPhone,
        String insuranceNumber,
        String allergies,
        String medicalHistory,
        boolean active,
        @NotNull(message = "Hospital id is required") UUID hospitalId
) {
}
