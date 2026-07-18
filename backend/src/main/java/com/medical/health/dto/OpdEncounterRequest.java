package com.medical.health.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record OpdEncounterRequest(
        @NotNull(message = "Appointment id is required") UUID appointmentId,
        @NotBlank(message = "Consultation notes are required") String notes,
        String prescription,
        Double billingAmount
) {
}
