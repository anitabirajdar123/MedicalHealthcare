package com.medical.health.report;

/**
 * Reports the platform can produce.
 *
 * <p>An audit report is specified but not offered here: no audit log table exists yet, and a
 * report over data that is not being recorded would be misleading. It becomes available once
 * audit logging is implemented.</p>
 */
public enum ReportType {
    REVENUE,
    PATIENT,
    DOCTOR,
    APPOINTMENT,
    LABORATORY,
    PHARMACY,
    INVENTORY
}
