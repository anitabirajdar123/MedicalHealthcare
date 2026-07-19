package com.medical.health.dto;

import com.medical.health.entity.NotificationChannel;
import com.medical.health.entity.NotificationStatus;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID hospitalId,
        NotificationChannel channel,
        NotificationStatus status,
        String recipient,
        UUID recipientUserId,
        String subject,
        String body,
        String templateCode,
        String referenceType,
        UUID referenceId,
        int attempts,
        int maxAttempts,
        Instant nextAttemptAt,
        String lastError,
        Instant sentAt,
        Instant createdAt
) {
}
