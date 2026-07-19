package com.medical.health.service;

import com.medical.health.report.ReportFormat;
import com.medical.health.report.ReportTable;
import com.medical.health.report.ReportType;

import java.time.LocalDate;
import java.util.UUID;

public interface ReportService {

    /**
     * Builds a report as data.
     *
     * @param hospitalId restricts the report to one hospital, or {@code null} for all
     * @param from       inclusive start date; ignored by snapshot reports
     * @param to         inclusive end date; ignored by snapshot reports
     */
    ReportTable generate(ReportType type, UUID hospitalId, LocalDate from, LocalDate to);

    /**
     * Renders a report into a downloadable document.
     */
    ExportedReport export(ReportType type, ReportFormat format, UUID hospitalId, LocalDate from, LocalDate to);

    /**
     * A rendered report ready to be streamed to the client.
     *
     * @param filename    suggested download filename, including extension
     * @param contentType MIME type for the response
     * @param content     document bytes
     */
    record ExportedReport(String filename, String contentType, byte[] content) {
    }
}
