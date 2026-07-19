package com.medical.health.service.impl;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.NotificationTemplateRequest;
import com.medical.health.dto.NotificationTemplateResponse;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.NotificationTemplate;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.mapper.NotificationMapper;
import com.medical.health.notification.TemplateRenderer;
import com.medical.health.repository.HospitalRepository;
import com.medical.health.repository.NotificationTemplateRepository;
import com.medical.health.service.NotificationTemplateService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class NotificationTemplateServiceImpl implements NotificationTemplateService {

    private final NotificationTemplateRepository templateRepository;
    private final HospitalRepository hospitalRepository;
    private final NotificationMapper notificationMapper;
    private final TemplateRenderer templateRenderer;

    public NotificationTemplateServiceImpl(NotificationTemplateRepository templateRepository,
                                           HospitalRepository hospitalRepository,
                                           NotificationMapper notificationMapper,
                                           TemplateRenderer templateRenderer) {
        this.templateRepository = templateRepository;
        this.hospitalRepository = hospitalRepository;
        this.notificationMapper = notificationMapper;
        this.templateRenderer = templateRenderer;
    }

    @Override
    public NotificationTemplateResponse create(NotificationTemplateRequest request) {
        if (templateRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BadRequestException("Template code already exists");
        }

        NotificationTemplate template = new NotificationTemplate();
        template.setCode(request.code());
        applyRequest(template, request);

        return toResponse(templateRepository.save(template));
    }

    @Override
    public NotificationTemplateResponse update(UUID id, NotificationTemplateRequest request) {
        NotificationTemplate template = findOrThrow(id);

        if (!template.getCode().equalsIgnoreCase(request.code())
                && templateRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BadRequestException("Template code already exists");
        }
        template.setCode(request.code());
        applyRequest(template, request);
        template.setUpdatedAt(Instant.now());

        return toResponse(templateRepository.save(template));
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationTemplateResponse get(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationTemplateResponse> search(String search, Boolean active, Pageable pageable) {
        return PageResponse.from(templateRepository.search(search, active, pageable), this::toResponse);
    }

    @Override
    public void deactivate(UUID id) {
        NotificationTemplate template = findOrThrow(id);
        template.setActive(false);
        template.setUpdatedAt(Instant.now());
        templateRepository.save(template);
    }

    private void applyRequest(NotificationTemplate template, NotificationTemplateRequest request) {
        template.setChannel(request.channel());
        template.setSubject(request.subject());
        template.setBody(request.body());
        template.setDescription(request.description());
        template.setHospital(resolveHospital(request.hospitalId()));
    }

    private Hospital resolveHospital(UUID hospitalId) {
        if (hospitalId == null) {
            return null;
        }
        return hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));
    }

    /**
     * Adds the placeholder list to the mapped response so callers can see what variables to supply.
     */
    private NotificationTemplateResponse toResponse(NotificationTemplate template) {
        NotificationTemplateResponse mapped = notificationMapper.toTemplateResponse(template);
        return new NotificationTemplateResponse(
                mapped.id(), mapped.hospitalId(), mapped.code(), mapped.channel(), mapped.subject(),
                mapped.body(), mapped.description(),
                templateRenderer.extractVariables(template.getSubject(), template.getBody()),
                mapped.active(), mapped.createdAt(), mapped.updatedAt());
    }

    private NotificationTemplate findOrThrow(UUID id) {
        return templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification template not found"));
    }
}
