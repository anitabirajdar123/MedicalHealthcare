package com.medical.health.service;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.NotificationTemplateRequest;
import com.medical.health.dto.NotificationTemplateResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface NotificationTemplateService {

    NotificationTemplateResponse create(NotificationTemplateRequest request);

    NotificationTemplateResponse update(UUID id, NotificationTemplateRequest request);

    NotificationTemplateResponse get(UUID id);

    PageResponse<NotificationTemplateResponse> search(String search, Boolean active, Pageable pageable);

    /** Soft-deletes the template so already-sent notifications keep a valid template reference. */
    void deactivate(UUID id);
}
