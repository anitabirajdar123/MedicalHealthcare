package com.medical.health.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Externalised notification settings, bound from {@code app.notifications.*}.
 */
@Component
@ConfigurationProperties(prefix = "app.notifications")
@Getter
@Setter
public class NotificationProperties {

    /** Turns the background dispatcher on or off, e.g. to keep it idle in tests. */
    private boolean dispatchEnabled = true;

    /** Notifications claimed per dispatch cycle. */
    private int batchSize = 50;

    /** Delivery attempts before a message is parked as FAILED. */
    private int maxAttempts = 5;

    /** First retry delay in seconds; doubles with each failed attempt. */
    private long retryBackoffSeconds = 60;

    /** Upper bound on the exponential backoff, in seconds. */
    private long maxBackoffSeconds = 3600;

    private String emailFrom = "no-reply@medicalhealth.local";

    private boolean smsSimulated = true;

    private boolean whatsappSimulated = true;

    private boolean pushSimulated = true;
}
