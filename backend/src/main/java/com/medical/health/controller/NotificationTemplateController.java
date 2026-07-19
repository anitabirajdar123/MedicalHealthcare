package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.common.PageResponse;
import com.medical.health.dto.NotificationTemplateRequest;
import com.medical.health.dto.NotificationTemplateResponse;
import com.medical.health.service.NotificationTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications/templates")
@Tag(name = "Notifications - Templates", description = "Reusable message bodies with {{placeholder}} variables")
public class NotificationTemplateController {

    private final NotificationTemplateService templateService;

    public NotificationTemplateController(NotificationTemplateService templateService) {
        this.templateService = templateService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Create a notification template")
    public ResponseEntity<ApiResponse<NotificationTemplateResponse>> create(
            @Valid @RequestBody NotificationTemplateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(templateService.create(request), "Template created"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Update a notification template")
    public ResponseEntity<ApiResponse<NotificationTemplateResponse>> update(
            @PathVariable UUID id, @Valid @RequestBody NotificationTemplateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(templateService.update(id, request), "Template updated"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Fetch a template and the variables it expects")
    public ResponseEntity<ApiResponse<NotificationTemplateResponse>> get(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(templateService.get(id), "Template retrieved"));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Search notification templates")
    public ResponseEntity<ApiResponse<PageResponse<NotificationTemplateResponse>>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "code", direction = Sort.Direction.ASC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                templateService.search(search, active, pageable), "Templates retrieved"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN')")
    @Operation(summary = "Deactivate a template", description = "Soft delete; sent notifications keep their reference")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable UUID id) {
        templateService.deactivate(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Template deactivated"));
    }
}
