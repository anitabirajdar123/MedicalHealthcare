package com.medical.health.repository;

import com.medical.health.entity.Notification;
import com.medical.health.entity.NotificationChannel;
import com.medical.health.entity.NotificationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.QueryHint;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    /**
     * Claims a batch of due notifications for delivery.
     *
     * <p>The pessimistic lock combined with the {@code -2} lock-timeout hint (Hibernate's
     * SKIP LOCKED) means a second application instance skips rows already claimed by the first
     * rather than blocking on them, so the dispatcher scales horizontally without double-sending.
     * On engines without SKIP LOCKED support the hint degrades to ordinary row locking, which is
     * still correct — just less concurrent.</p>
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("""
            SELECT n FROM Notification n
            WHERE n.status = com.medical.health.entity.NotificationStatus.PENDING
              AND n.nextAttemptAt <= :now
            ORDER BY n.nextAttemptAt ASC
            """)
    List<Notification> claimDue(@Param("now") Instant now, Pageable pageable);

    @Query("""
            SELECT n FROM Notification n
            WHERE (:hospitalId IS NULL OR n.hospital.id = :hospitalId)
              AND (:status IS NULL OR n.status = :status)
              AND (:channel IS NULL OR n.channel = :channel)
              AND (:recipient IS NULL OR LOWER(n.recipient) LIKE LOWER(CONCAT('%', :recipient, '%')))
            """)
    Page<Notification> search(@Param("hospitalId") UUID hospitalId,
                              @Param("status") NotificationStatus status,
                              @Param("channel") NotificationChannel channel,
                              @Param("recipient") String recipient,
                              Pageable pageable);

    long countByStatus(NotificationStatus status);
}
