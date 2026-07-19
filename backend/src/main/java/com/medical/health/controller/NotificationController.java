package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.common.PageResponse;
import com.medical.health.dto.NotificationRequest;
import com.medical.health.dto.NotificationResponse;
import com.medical.health.entity.NotificationChannel;
import com.medical.health.entity.NotificationStatus;
import com.medical.health.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Outbound email, SMS, WhatsApp and push messages")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','DOCTOR','RECEPTIONIST','NURSE','LAB_TECHNICIAN')")
    @Operation(summary = "Queue a notification",
            description = "Accepted for background delivery; a 201 means queued, not yet sent.")
    public ResponseEntity<ApiResponse<NotificationResponse>> queue(@Valid @RequestBody NotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(notificationService.queue(request), "Notification queued"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Fetch a notification, including its delivery state and last error")
    public ResponseEntity<ApiResponse<NotificationResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.get(id), "Notification retrieved"));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Search notifications by status, channel and recipient")
    public ResponseEntity<ApiResponse<PageResponse<NotificationResponse>>> search(
            @RequestParam(required = false) UUID hospitalId,
            @RequestParam(required = false) NotificationStatus status,
            @RequestParam(required = false) NotificationChannel channel,
            @RequestParam(required = false) String recipient,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                notificationService.search(hospitalId, status, channel, recipient, pageable),
                "Notifications retrieved"));
    }

    @PostMapping("/{id}/retry")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Requeue a failed notification with a fresh attempt budget")
    public ResponseEntity<ApiResponse<NotificationResponse>> retry(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.retry(id), "Notification requeued"));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Cancel a notification that has not been delivered yet")
    public ResponseEntity<ApiResponse<NotificationResponse>> cancel(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(notificationService.cancel(id), "Notification cancelled"));
    }
}
