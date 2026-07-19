package com.medical.health.dto;

import com.medical.health.entity.NotificationChannel;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record NotificationTemplateResponse(
        UUID id,
        UUID hospitalId,
        String code,
        NotificationChannel channel,
        String subject,
        String body,
        String description,
        /** Placeholders the template expects, so callers know what variables to supply. */
        Set<String> variables,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
