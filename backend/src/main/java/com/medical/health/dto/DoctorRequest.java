package com.medical.health.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DoctorRequest(
        @NotBlank(message = "Doctor number is required") String doctorNumber,
        @NotBlank(message = "First name is required") String firstName,
        @NotBlank(message = "Last name is required") String lastName,
        String qualification,
        String specialization,
        Integer experienceYears,
        Double consultationFee,
        boolean active,
        @NotNull(message = "Department id is required") UUID departmentId
) {
}
