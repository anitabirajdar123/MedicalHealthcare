package com.medical.health.service;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.NotificationRequest;
import com.medical.health.dto.NotificationResponse;
import com.medical.health.entity.NotificationChannel;
import com.medical.health.entity.NotificationStatus;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface NotificationService {

    /**
     * Persists a message for background delivery and returns immediately.
     */
    NotificationResponse queue(NotificationRequest request);

    NotificationResponse get(UUID id);

    PageResponse<NotificationResponse> search(UUID hospitalId, NotificationStatus status,
                                              NotificationChannel channel, String recipient, Pageable pageable);

    /**
     * Returns a failed message to the queue with a fresh attempt budget.
     */
    NotificationResponse retry(UUID id);

    /**
     * Stops a message that has not been delivered yet.
     */
    NotificationResponse cancel(UUID id);
}
