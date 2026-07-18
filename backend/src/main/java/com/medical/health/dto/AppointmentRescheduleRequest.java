package com.medical.health.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record AppointmentRescheduleRequest(
        @NotNull(message = "Appointment time is required") LocalDateTime appointmentTime
) {
}
