package com.medical.health.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record MedicineRequest(
        @NotBlank String name,
        @NotBlank String dosage,
        @NotNull @Positive Integer stockQuantity,
        @NotNull @Positive Double price
) {
}
