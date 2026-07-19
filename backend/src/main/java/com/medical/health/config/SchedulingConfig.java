package com.medical.health.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables the background schedulers, currently the notification dispatcher.
 *
 * <p>Spring's scheduler is used rather than Quartz because durability already comes from the
 * notifications table itself: an undelivered row survives a restart and is picked up by whichever
 * instance polls next, and concurrent instances are separated by SKIP LOCKED rather than by a
 * scheduler-level lock. Quartz would earn its keep once cron-defined, business-configurable jobs
 * are needed; a fixed-delay drain of a database queue does not need a job store.</p>
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
