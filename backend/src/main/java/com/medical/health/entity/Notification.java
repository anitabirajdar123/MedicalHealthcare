package com.medical.health.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * A queued outbound message.
 *
 * <p>This table is a transactional outbox: callers persist a row and return, and the dispatcher
 * delivers it out of band. Clinical workflows therefore never block on, or fail because of, a
 * third-party gateway.</p>
 */
@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, length = 50)
    private NotificationChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private NotificationStatus status = NotificationStatus.PENDING;

    /** Email address, phone number in E.164 form, or device token depending on the channel. */
    @Column(name = "recipient", nullable = false)
    private String recipient;

    /** Optional link to the platform user, for in-app notification history. */
    @Column(name = "recipient_user_id")
    private UUID recipientUserId;

    @Column(name = "subject")
    private String subject;

    @Column(name = "body", nullable = false, length = 4000)
    private String body;

    /** Template this message was rendered from, retained for traceability. */
    @Column(name = "template_code", length = 100)
    private String templateCode;

    /** Originating domain object, e.g. {@code APPOINTMENT} or {@code LAB_ORDER}. */
    @Column(name = "reference_type", length = 50)
    private String referenceType;

    @Column(name = "reference_id")
    private UUID referenceId;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts = 5;

    /** Earliest time the dispatcher may try again; drives the retry backoff. */
    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt = Instant.now();

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at")
    private Instant updatedAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hospital_id")
    private Hospital hospital;

    /**
     * @return {@code true} when the attempt budget is exhausted and the message must not be retried
     */
    public boolean hasExhaustedAttempts() {
        return attempts >= maxAttempts;
    }
}
