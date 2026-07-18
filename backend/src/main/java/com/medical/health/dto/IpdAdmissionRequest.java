package com.medical.health.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record IpdAdmissionRequest(
        @NotNull(message = "Patient id is required") UUID patientId,
        String ward,
        String bedNumber,
        LocalDate admissionDate,
        @NotBlank(message = "Status is required") String status
) {
}
