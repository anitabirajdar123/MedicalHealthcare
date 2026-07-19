package com.medical.health.scheduler;

import com.medical.health.config.NotificationProperties;
import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationChannel;
import com.medical.health.entity.NotificationStatus;
import com.medical.health.notification.NotificationSender;
import com.medical.health.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Drains the notification outbox.
 *
 * <p>Runs on a fixed delay, claims a batch of due messages and delivers each one. A failure is
 * rescheduled with exponential backoff until the attempt budget runs out, after which the message
 * is parked as {@link NotificationStatus#FAILED} for a human to inspect or retry.</p>
 */
@Component
public class NotificationDispatcher {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatcher.class);
    private static final int MAX_ERROR_LENGTH = 1000;

    private final NotificationRepository notificationRepository;
    private final NotificationProperties properties;
    private final Map<NotificationChannel, NotificationSender> senders = new EnumMap<>(NotificationChannel.class);

    /**
     * Senders are injected as a list and indexed by channel, so a new channel needs no change here.
     */
    public NotificationDispatcher(NotificationRepository notificationRepository,
                                  NotificationProperties properties,
                                  List<NotificationSender> senderList) {
        this.notificationRepository = notificationRepository;
        this.properties = properties;
        senderList.forEach(sender -> senders.put(sender.channel(), sender));
    }

    /**
     * Claims and delivers one batch of due notifications.
     *
     * @return the number of messages processed, useful for tests and metrics
     */
    @Scheduled(fixedDelayString = "${app.notifications.dispatch-interval-ms:15000}")
    @Transactional(propagation = Propagation.REQUIRED)
    public int dispatchBatch() {
        if (!properties.isDispatchEnabled()) {
            return 0;
        }

        List<Notification> due = notificationRepository.claimDue(
                Instant.now(), PageRequest.of(0, properties.getBatchSize()));
        if (due.isEmpty()) {
            return 0;
        }

        log.debug("Dispatching {} notification(s)", due.size());
        due.forEach(this::deliver);
        notificationRepository.saveAll(due);
        return due.size();
    }

    private void deliver(Notification notification) {
        notification.setAttempts(notification.getAttempts() + 1);
        notification.setUpdatedAt(Instant.now());

        NotificationSender sender = senders.get(notification.getChannel());
        if (sender == null) {
            // No sender for the channel is a configuration fault, not a transient one: fail it outright.
            fail(notification, "No sender registered for channel " + notification.getChannel(), false);
            return;
        }

        try {
            sender.send(notification);
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(Instant.now());
            notification.setLastError(null);
        } catch (RuntimeException ex) {
            log.warn("Notification {} failed on attempt {}/{}: {}",
                    notification.getId(), notification.getAttempts(), notification.getMaxAttempts(), ex.getMessage());
            fail(notification, ex.getMessage(), true);
        }
    }

    /**
     * Records a failure, rescheduling it when retries remain and the fault is transient.
     */
    private void fail(Notification notification, String error, boolean retryable) {
        notification.setLastError(truncate(error));

        if (retryable && !notification.hasExhaustedAttempts()) {
            notification.setStatus(NotificationStatus.PENDING);
            notification.setNextAttemptAt(Instant.now().plus(backoffSeconds(notification.getAttempts()), ChronoUnit.SECONDS));
        } else {
            notification.setStatus(NotificationStatus.FAILED);
        }
    }

    /**
     * Exponential backoff, capped so a long-broken gateway does not push retries years out.
     */
    private long backoffSeconds(int attempts) {
        long backoff = properties.getRetryBackoffSeconds() * (1L << Math.min(attempts - 1, 16));
        return Math.min(backoff, properties.getMaxBackoffSeconds());
    }

    private String truncate(String error) {
        if (error == null) {
            return null;
        }
        return error.length() <= MAX_ERROR_LENGTH ? error : error.substring(0, MAX_ERROR_LENGTH);
    }
}
