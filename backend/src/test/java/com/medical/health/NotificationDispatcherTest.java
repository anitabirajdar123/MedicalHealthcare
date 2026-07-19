package com.medical.health;

import com.medical.health.config.NotificationProperties;
import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationChannel;
import com.medical.health.entity.NotificationStatus;
import com.medical.health.notification.NotificationDeliveryException;
import com.medical.health.notification.NotificationSender;
import com.medical.health.repository.NotificationRepository;
import com.medical.health.scheduler.NotificationDispatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NotificationDispatcherTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationProperties properties;
    private RecordingSender emailSender;

    @BeforeEach
    void setUp() {
        properties = new NotificationProperties();
        emailSender = new RecordingSender(NotificationChannel.EMAIL);
    }

    @Test
    void successfulDeliveryShouldMarkMessageSent() {
        Notification notification = pending(NotificationChannel.EMAIL);
        NotificationDispatcher dispatcher = dispatcher(List.of(emailSender), notification);

        int processed = dispatcher.dispatchBatch();

        assertEquals(1, processed);
        assertEquals(NotificationStatus.SENT, notification.getStatus());
        assertEquals(1, notification.getAttempts());
        assertNotNull(notification.getSentAt());
        assertNull(notification.getLastError());
        assertEquals(1, emailSender.sent.size());
    }

    @Test
    void failureShouldRescheduleWithBackoffWhileAttemptsRemain() {
        Notification notification = pending(NotificationChannel.EMAIL);
        emailSender.failure = new NotificationDeliveryException("SMTP down");
        NotificationDispatcher dispatcher = dispatcher(List.of(emailSender), notification);

        Instant before = Instant.now();
        dispatcher.dispatchBatch();

        assertEquals(NotificationStatus.PENDING, notification.getStatus());
        assertEquals(1, notification.getAttempts());
        assertEquals("SMTP down", notification.getLastError());
        assertTrue(notification.getNextAttemptAt().isAfter(before), "retry must be pushed into the future");
    }

    @Test
    void backoffShouldGrowWithEachAttempt() {
        Notification notification = pending(NotificationChannel.EMAIL);
        notification.setAttempts(3);
        emailSender.failure = new NotificationDeliveryException("still down");
        NotificationDispatcher dispatcher = dispatcher(List.of(emailSender), notification);

        Instant before = Instant.now();
        dispatcher.dispatchBatch();

        // 4th attempt: 60s * 2^3 = 480s, well beyond the first retry's 60s.
        assertTrue(notification.getNextAttemptAt().isAfter(before.plusSeconds(400)));
    }

    @Test
    void backoffShouldBeCapped() {
        Notification notification = pending(NotificationChannel.EMAIL);
        notification.setMaxAttempts(50);
        notification.setAttempts(30);
        emailSender.failure = new NotificationDeliveryException("long outage");
        NotificationDispatcher dispatcher = dispatcher(List.of(emailSender), notification);

        Instant before = Instant.now();
        dispatcher.dispatchBatch();

        assertTrue(notification.getNextAttemptAt().isBefore(
                before.plusSeconds(properties.getMaxBackoffSeconds() + 60)));
    }

    @Test
    void exhaustedAttemptsShouldParkMessageAsFailed() {
        Notification notification = pending(NotificationChannel.EMAIL);
        notification.setAttempts(4);
        notification.setMaxAttempts(5);
        emailSender.failure = new NotificationDeliveryException("gone");
        NotificationDispatcher dispatcher = dispatcher(List.of(emailSender), notification);

        dispatcher.dispatchBatch();

        assertEquals(5, notification.getAttempts());
        assertEquals(NotificationStatus.FAILED, notification.getStatus());
    }

    @Test
    void missingSenderShouldFailImmediatelyWithoutRetrying() {
        Notification notification = pending(NotificationChannel.PUSH);
        NotificationDispatcher dispatcher = dispatcher(List.of(emailSender), notification);

        dispatcher.dispatchBatch();

        assertEquals(NotificationStatus.FAILED, notification.getStatus());
        assertTrue(notification.getLastError().contains("No sender registered"));
    }

    @Test
    void dispatchShouldBeSkippedWhenDisabled() {
        properties.setDispatchEnabled(false);
        NotificationDispatcher dispatcher = dispatcher(List.of(emailSender), pending(NotificationChannel.EMAIL));

        assertEquals(0, dispatcher.dispatchBatch());
        assertEquals(0, emailSender.sent.size());
    }

    @Test
    void oneFailureShouldNotStopTheRestOfTheBatch() {
        Notification first = pending(NotificationChannel.EMAIL);
        Notification second = pending(NotificationChannel.EMAIL);
        RecordingSender flaky = new RecordingSender(NotificationChannel.EMAIL) {
            @Override
            public void send(Notification notification) {
                if (notification == first) {
                    throw new NotificationDeliveryException("transient");
                }
                sent.add(notification);
            }
        };
        NotificationDispatcher dispatcher = dispatcher(List.of(flaky), first, second);

        assertEquals(2, dispatcher.dispatchBatch());
        assertEquals(NotificationStatus.PENDING, first.getStatus());
        assertEquals(NotificationStatus.SENT, second.getStatus());
    }

    private NotificationDispatcher dispatcher(List<NotificationSender> senders, Notification... due) {
        when(notificationRepository.claimDue(any(Instant.class), any(Pageable.class))).thenReturn(List.of(due));
        return new NotificationDispatcher(notificationRepository, properties, senders);
    }

    private Notification pending(NotificationChannel channel) {
        Notification notification = new Notification();
        notification.setId(UUID.randomUUID());
        notification.setChannel(channel);
        notification.setStatus(NotificationStatus.PENDING);
        notification.setRecipient("patient@example.com");
        notification.setBody("Body");
        notification.setMaxAttempts(5);
        return notification;
    }

    /** Test double that records deliveries and can be told to fail. */
    private static class RecordingSender implements NotificationSender {

        private final NotificationChannel channel;
        protected final List<Notification> sent = new ArrayList<>();
        private RuntimeException failure;

        RecordingSender(NotificationChannel channel) {
            this.channel = channel;
        }

        @Override
        public NotificationChannel channel() {
            return channel;
        }

        @Override
        public void send(Notification notification) {
            if (failure != null) {
                throw failure;
            }
            sent.add(notification);
        }
    }
}
