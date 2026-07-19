package com.medical.health.service.impl;

import com.medical.health.common.PageResponse;
import com.medical.health.config.NotificationProperties;
import com.medical.health.dto.NotificationRequest;
import com.medical.health.dto.NotificationResponse;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationChannel;
import com.medical.health.entity.NotificationStatus;
import com.medical.health.entity.NotificationTemplate;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.mapper.NotificationMapper;
import com.medical.health.notification.TemplateRenderer;
import com.medical.health.repository.HospitalRepository;
import com.medical.health.repository.NotificationRepository;
import com.medical.health.repository.NotificationTemplateRepository;
import com.medical.health.service.NotificationService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationTemplateRepository templateRepository;
    private final HospitalRepository hospitalRepository;
    private final NotificationMapper notificationMapper;
    private final TemplateRenderer templateRenderer;
    private final NotificationProperties properties;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   NotificationTemplateRepository templateRepository,
                                   HospitalRepository hospitalRepository,
                                   NotificationMapper notificationMapper,
                                   TemplateRenderer templateRenderer,
                                   NotificationProperties properties) {
        this.notificationRepository = notificationRepository;
        this.templateRepository = templateRepository;
        this.hospitalRepository = hospitalRepository;
        this.notificationMapper = notificationMapper;
        this.templateRenderer = templateRenderer;
        this.properties = properties;
    }

    @Override
    public NotificationResponse queue(NotificationRequest request) {
        Notification notification = new Notification();
        notification.setChannel(request.channel());
        notification.setRecipient(request.recipient());
        notification.setRecipientUserId(request.recipientUserId());
        notification.setReferenceType(request.referenceType());
        notification.setReferenceId(request.referenceId());
        notification.setMaxAttempts(properties.getMaxAttempts());
        notification.setHospital(resolveHospital(request.hospitalId()));

        if (request.usesTemplate()) {
            applyTemplate(notification, request);
        } else {
            applyLiteralContent(notification, request);
        }
        validateRecipientFormat(notification);

        return notificationMapper.toResponse(notificationRepository.save(notification));
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationResponse get(UUID id) {
        return notificationMapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> search(UUID hospitalId, NotificationStatus status,
                                                     NotificationChannel channel, String recipient,
                                                     Pageable pageable) {
        return PageResponse.from(
                notificationRepository.search(hospitalId, status, channel, recipient, pageable),
                notificationMapper::toResponse);
    }

    @Override
    public NotificationResponse retry(UUID id) {
        Notification notification = findOrThrow(id);
        if (notification.getStatus() == NotificationStatus.SENT) {
            throw new BadRequestException("Notification has already been sent");
        }

        notification.setStatus(NotificationStatus.PENDING);
        notification.setAttempts(0);
        notification.setNextAttemptAt(Instant.now());
        notification.setLastError(null);
        notification.setUpdatedAt(Instant.now());

        return notificationMapper.toResponse(notificationRepository.save(notification));
    }

    @Override
    public NotificationResponse cancel(UUID id) {
        Notification notification = findOrThrow(id);
        if (notification.getStatus() == NotificationStatus.SENT) {
            throw new BadRequestException("Notification has already been sent and cannot be cancelled");
        }

        notification.setStatus(NotificationStatus.CANCELLED);
        notification.setUpdatedAt(Instant.now());

        return notificationMapper.toResponse(notificationRepository.save(notification));
    }

    /**
     * Renders the message from a stored template, checking the template serves the requested channel.
     */
    private void applyTemplate(Notification notification, NotificationRequest request) {
        if (request.body() != null || request.subject() != null) {
            throw new BadRequestException("Provide either a template code or literal content, not both");
        }

        NotificationTemplate template = templateRepository.findByCodeIgnoreCase(request.templateCode())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Notification template '%s' not found".formatted(request.templateCode())));
        if (!template.isActive()) {
            throw new BadRequestException("Notification template '%s' is inactive".formatted(template.getCode()));
        }
        if (template.getChannel() != request.channel()) {
            throw new BadRequestException("Template '%s' targets %s but the request is for %s"
                    .formatted(template.getCode(), template.getChannel(), request.channel()));
        }

        notification.setTemplateCode(template.getCode());
        notification.setSubject(templateRenderer.render(template.getSubject(), request.variables()));
        notification.setBody(templateRenderer.render(template.getBody(), request.variables()));
    }

    private void applyLiteralContent(Notification notification, NotificationRequest request) {
        if (request.body() == null || request.body().isBlank()) {
            throw new BadRequestException("Either a template code or a message body is required");
        }
        notification.setSubject(request.subject());
        notification.setBody(request.body());
    }

    /**
     * Rejects recipients that obviously do not suit the channel, so the message fails at the API
     * boundary rather than after several pointless gateway retries.
     */
    private void validateRecipientFormat(Notification notification) {
        String recipient = notification.getRecipient();
        boolean valid = switch (notification.getChannel()) {
            case EMAIL -> recipient.contains("@") && !recipient.startsWith("@") && !recipient.endsWith("@");
            case SMS, WHATSAPP -> recipient.matches("\\+?[0-9][0-9\\-\\s]{6,19}");
            case PUSH -> !recipient.isBlank();
        };
        if (!valid) {
            throw new BadRequestException(
                    "Recipient '%s' is not valid for channel %s".formatted(recipient, notification.getChannel()));
        }
    }

    private Hospital resolveHospital(UUID hospitalId) {
        if (hospitalId == null) {
            return null;
        }
        return hospitalRepository.findById(hospitalId)
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));
    }

    private Notification findOrThrow(UUID id) {
        return notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
    }
}
