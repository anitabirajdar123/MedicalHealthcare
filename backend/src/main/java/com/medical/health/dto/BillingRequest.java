package com.medical.health.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record BillingRequest(
        @NotNull UUID patientId,
        @NotBlank String insurancePolicyNumber,
        @NotNull @Positive BigDecimal amount,
        @NotBlank String status
) {
}
