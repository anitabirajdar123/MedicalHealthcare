package com.medical.health;

import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationChannel;
import com.medical.health.entity.NotificationStatus;
import com.medical.health.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Executes the dispatcher's claim query and the notification search filters against a real SQL
 * engine, since the dispatcher tests mock the repository entirely.
 */
@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class NotificationRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    void claimDueShouldReturnOnlyPendingMessagesThatAreDue() {
        Notification due = persist(NotificationStatus.PENDING, Instant.now().minus(1, ChronoUnit.MINUTES));
        persist(NotificationStatus.PENDING, Instant.now().plus(1, ChronoUnit.HOURS));
        persist(NotificationStatus.SENT, Instant.now().minus(1, ChronoUnit.HOURS));
        persist(NotificationStatus.FAILED, Instant.now().minus(1, ChronoUnit.HOURS));
        persist(NotificationStatus.CANCELLED, Instant.now().minus(1, ChronoUnit.HOURS));
        entityManager.flush();
        entityManager.clear();

        List<Notification> claimed = notificationRepository.claimDue(Instant.now(), PageRequest.of(0, 50));

        assertEquals(1, claimed.size());
        assertEquals(due.getId(), claimed.get(0).getId());
    }

    @Test
    void claimDueShouldRespectTheBatchSize() {
        for (int i = 0; i < 5; i++) {
            persist(NotificationStatus.PENDING, Instant.now().minus(i + 1, ChronoUnit.MINUTES));
        }
        entityManager.flush();

        assertEquals(3, notificationRepository.claimDue(Instant.now(), PageRequest.of(0, 3)).size());
    }

    @Test
    void claimDueShouldReturnOldestFirst() {
        Notification oldest = persist(NotificationStatus.PENDING, Instant.now().minus(3, ChronoUnit.HOURS));
        persist(NotificationStatus.PENDING, Instant.now().minus(1, ChronoUnit.HOURS));
        entityManager.flush();
        entityManager.clear();

        assertEquals(oldest.getId(), notificationRepository.claimDue(Instant.now(), PageRequest.of(0, 10)).get(0).getId());
    }

    @Test
    void searchShouldIgnoreNullFiltersAndMatchOnStatusAndChannel() {
        persist(NotificationStatus.PENDING, Instant.now());
        persist(NotificationStatus.SENT, Instant.now());
        entityManager.flush();

        assertEquals(2, notificationRepository.search(null, null, null, null, PageRequest.of(0, 10)).getTotalElements());
        assertEquals(1, notificationRepository.search(null, NotificationStatus.SENT, null, null, PageRequest.of(0, 10)).getTotalElements());
        assertEquals(2, notificationRepository.search(null, null, NotificationChannel.EMAIL, null, PageRequest.of(0, 10)).getTotalElements());
        assertEquals(0, notificationRepository.search(null, null, NotificationChannel.SMS, null, PageRequest.of(0, 10)).getTotalElements());
    }

    @Test
    void searchShouldMatchRecipientCaseInsensitively() {
        persist(NotificationStatus.PENDING, Instant.now());
        entityManager.flush();

        assertTrue(notificationRepository.search(null, null, null, "PATIENT@", PageRequest.of(0, 10)).getTotalElements() > 0);
    }

    private Notification persist(NotificationStatus status, Instant nextAttemptAt) {
        Notification notification = new Notification();
        notification.setChannel(NotificationChannel.EMAIL);
        notification.setStatus(status);
        notification.setRecipient("patient@example.com");
        notification.setBody("Your report is ready.");
        notification.setNextAttemptAt(nextAttemptAt);
        entityManager.persist(notification);
        return notification;
    }
}
