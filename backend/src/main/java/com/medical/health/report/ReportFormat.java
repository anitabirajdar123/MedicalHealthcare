package com.medical.health.report;

/**
 * Output format for a report. {@link #JSON} is served directly by the controller; the others are
 * produced by a {@code ReportExporter}.
 */
public enum ReportFormat {
    JSON,
    EXCEL,
    PDF
}
