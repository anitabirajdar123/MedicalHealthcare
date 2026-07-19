package com.medical.health;

import com.medical.health.config.NotificationProperties;
import com.medical.health.dto.NotificationRequest;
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
import com.medical.health.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private NotificationTemplateRepository templateRepository;
    @Mock
    private HospitalRepository hospitalRepository;
    @Mock
    private NotificationMapper notificationMapper;

    private NotificationServiceImpl notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationServiceImpl(notificationRepository, templateRepository,
                hospitalRepository, notificationMapper, new TemplateRenderer(), new NotificationProperties());
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void literalMessageShouldBeQueuedAsPending() {
        notificationService.queue(new NotificationRequest(null, NotificationChannel.EMAIL, "patient@example.com",
                null, null, null, "Results ready", "Your report is available.", null, null));

        Notification saved = capture();
        assertEquals(NotificationStatus.PENDING, saved.getStatus());
        assertEquals("Your report is available.", saved.getBody());
        assertEquals(0, saved.getAttempts());
    }

    @Test
    void templateShouldBeRenderedWithVariables() {
        stubTemplate("APPOINTMENT_REMINDER_EMAIL", NotificationChannel.EMAIL,
                "Appointment for {{patientName}}", "Dear {{patientName}}, see {{doctorName}} on {{date}}.");

        notificationService.queue(new NotificationRequest(null, NotificationChannel.EMAIL, "patient@example.com",
                null, "APPOINTMENT_REMINDER_EMAIL",
                Map.of("patientName", "Asha", "doctorName", "Dr Rao", "date", "2026-08-01"),
                null, null, "APPOINTMENT", UUID.randomUUID()));

        Notification saved = capture();
        assertEquals("Appointment for Asha", saved.getSubject());
        assertEquals("Dear Asha, see Dr Rao on 2026-08-01.", saved.getBody());
        assertEquals("APPOINTMENT_REMINDER_EMAIL", saved.getTemplateCode());
    }

    @Test
    void missingTemplateVariableShouldBeRejected() {
        stubTemplate("REMINDER", NotificationChannel.EMAIL, null, "Dear {{patientName}}, hello.");

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> notificationService.queue(new NotificationRequest(null, NotificationChannel.EMAIL,
                        "patient@example.com", null, "REMINDER", Map.of(), null, null, null, null)));

        assertTrue(ex.getMessage().contains("patientName"));
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void templateForAnotherChannelShouldBeRejected() {
        stubTemplate("SMS_ONLY", NotificationChannel.SMS, null, "Hello.");

        assertThrows(BadRequestException.class,
                () -> notificationService.queue(new NotificationRequest(null, NotificationChannel.EMAIL,
                        "patient@example.com", null, "SMS_ONLY", Map.of(), null, null, null, null)));
    }

    @Test
    void inactiveTemplateShouldBeRejected() {
        NotificationTemplate template = stubTemplate("OLD", NotificationChannel.EMAIL, null, "Hello.");
        template.setActive(false);

        assertThrows(BadRequestException.class,
                () -> notificationService.queue(new NotificationRequest(null, NotificationChannel.EMAIL,
                        "patient@example.com", null, "OLD", Map.of(), null, null, null, null)));
    }

    @Test
    void unknownTemplateShouldBeRejected() {
        when(templateRepository.findByCodeIgnoreCase("NOPE")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> notificationService.queue(new NotificationRequest(null, NotificationChannel.EMAIL,
                        "patient@example.com", null, "NOPE", Map.of(), null, null, null, null)));
    }

    @Test
    void supplyingBothTemplateAndLiteralBodyShouldBeRejected() {
        stubTemplate("REMINDER", NotificationChannel.EMAIL, null, "Hello.");

        assertThrows(BadRequestException.class,
                () -> notificationService.queue(new NotificationRequest(null, NotificationChannel.EMAIL,
                        "patient@example.com", null, "REMINDER", Map.of(), null, "literal body", null, null)));
    }

    @Test
    void messageWithNeitherTemplateNorBodyShouldBeRejected() {
        assertThrows(BadRequestException.class,
                () -> notificationService.queue(new NotificationRequest(null, NotificationChannel.EMAIL,
                        "patient@example.com", null, null, null, "Subject only", null, null, null)));
    }

    @Test
    void emailRecipientWithoutAtSignShouldBeRejected() {
        assertThrows(BadRequestException.class,
                () -> notificationService.queue(new NotificationRequest(null, NotificationChannel.EMAIL,
                        "not-an-email", null, null, null, null, "Body", null, null)));
    }

    @Test
    void smsRecipientMustLookLikeAPhoneNumber() {
        assertThrows(BadRequestException.class,
                () -> notificationService.queue(new NotificationRequest(null, NotificationChannel.SMS,
                        "patient@example.com", null, null, null, null, "Body", null, null)));

        notificationService.queue(new NotificationRequest(null, NotificationChannel.SMS,
                "+919876543210", null, null, null, null, "Body", null, null));
        assertEquals("+919876543210", capture().getRecipient());
    }

    @Test
    void retryShouldResetAttemptsAndClearError() {
        Notification failed = new Notification();
        failed.setId(UUID.randomUUID());
        failed.setStatus(NotificationStatus.FAILED);
        failed.setAttempts(5);
        failed.setLastError("gateway timeout");
        when(notificationRepository.findById(failed.getId())).thenReturn(Optional.of(failed));

        notificationService.retry(failed.getId());

        assertEquals(NotificationStatus.PENDING, failed.getStatus());
        assertEquals(0, failed.getAttempts());
        assertNull(failed.getLastError());
    }

    @Test
    void alreadySentMessageCannotBeRetriedOrCancelled() {
        Notification sent = new Notification();
        sent.setId(UUID.randomUUID());
        sent.setStatus(NotificationStatus.SENT);
        when(notificationRepository.findById(sent.getId())).thenReturn(Optional.of(sent));

        assertThrows(BadRequestException.class, () -> notificationService.retry(sent.getId()));
        assertThrows(BadRequestException.class, () -> notificationService.cancel(sent.getId()));
    }

    private NotificationTemplate stubTemplate(String code, NotificationChannel channel, String subject, String body) {
        NotificationTemplate template = new NotificationTemplate();
        template.setId(UUID.randomUUID());
        template.setCode(code);
        template.setChannel(channel);
        template.setSubject(subject);
        template.setBody(body);
        template.setActive(true);
        when(templateRepository.findByCodeIgnoreCase(code)).thenReturn(Optional.of(template));
        return template;
    }

    private Notification capture() {
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        return captor.getValue();
    }
}
