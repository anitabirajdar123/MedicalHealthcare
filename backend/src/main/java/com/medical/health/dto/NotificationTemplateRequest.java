package com.medical.health.dto;

import com.medical.health.entity.NotificationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record NotificationTemplateRequest(
        UUID hospitalId,
        @NotBlank @Size(max = 100) String code,
        @NotNull NotificationChannel channel,
        @Size(max = 255) String subject,
        @NotBlank @Size(max = 4000) String body,
        @Size(max = 500) String description
) {
}
