package com.medical.health.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record EmrVisitRequest(
        @NotNull(message = "Appointment id is required") UUID appointmentId,
        @NotBlank(message = "Symptoms are required") String symptoms,
        String diagnosis,
        String vitals,
        String notes
) {
}
