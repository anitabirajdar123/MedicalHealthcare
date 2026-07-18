package com.medical.health.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record LabOrderRequest(
        @NotNull(message = "Patient id is required") UUID patientId,
        @NotBlank(message = "Test name is required") String testName,
        String status
) {
}
