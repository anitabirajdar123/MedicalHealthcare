package com.medical.health.dto;

import com.medical.health.entity.NotificationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.UUID;

/**
 * Queues an outbound message.
 *
 * <p>Supply either {@code templateCode} together with its {@code variables}, or a literal
 * {@code subject}/{@code body}. Providing neither, or both, is rejected: silently preferring one
 * would make the sent wording hard to predict.</p>
 */
public record NotificationRequest(
        UUID hospitalId,
        @NotNull NotificationChannel channel,
        @NotBlank @Size(max = 255) String recipient,
        UUID recipientUserId,
        @Size(max = 100) String templateCode,
        Map<String, String> variables,
        @Size(max = 255) String subject,
        @Size(max = 4000) String body,
        @Size(max = 50) String referenceType,
        UUID referenceId
) {

    /**
     * @return {@code true} when the message should be rendered from a stored template
     */
    public boolean usesTemplate() {
        return templateCode != null && !templateCode.isBlank();
    }
}
