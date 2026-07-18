package com.medical.health.dto;

import jakarta.validation.constraints.NotBlank;

public record AppointmentStatusRequest(
        @NotBlank(message = "Status is required") String status
) {
}
