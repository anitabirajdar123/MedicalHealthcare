package com.medical.health.report;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * The single shape every report produces.
 *
 * <p>Reports vary in their columns, not in their structure, so each one is written once as a
 * table and every output format renders it. The alternative — a bespoke DTO per report multiplied
 * by each export format — would mean N x 3 pieces of formatting code and a new exporter change
 * for every report added.</p>
 *
 * <p>Row values stay typed ({@code Number}, {@code String}, temporal) rather than pre-formatted
 * strings, so JSON consumers get real numbers and each exporter can apply its own formatting.</p>
 *
 * @param title       report heading
 * @param description what the report covers
 * @param columns     column definitions, aligned positionally with each row
 * @param rows        data rows, each the same length as {@code columns}
 * @param summary     headline figures shown above the table
 * @param fromDate    start of the reporting period, {@code null} when the report is a snapshot
 * @param toDate      end of the reporting period, {@code null} when the report is a snapshot
 * @param generatedAt when the report was produced
 */
public record ReportTable(
        String title,
        String description,
        List<ReportColumn> columns,
        List<List<Object>> rows,
        List<ReportSummaryItem> summary,
        LocalDate fromDate,
        LocalDate toDate,
        Instant generatedAt
) {

    /**
     * A column definition. {@code type} drives alignment and number formatting in the exporters.
     */
    public record ReportColumn(String label, ColumnType type) {

        public static ReportColumn text(String label) {
            return new ReportColumn(label, ColumnType.TEXT);
        }

        public static ReportColumn number(String label) {
            return new ReportColumn(label, ColumnType.NUMBER);
        }

        public static ReportColumn currency(String label) {
            return new ReportColumn(label, ColumnType.CURRENCY);
        }

        public static ReportColumn date(String label) {
            return new ReportColumn(label, ColumnType.DATE);
        }
    }

    /** A headline figure, e.g. "Total revenue" / 125000.00. */
    public record ReportSummaryItem(String label, Object value, ColumnType type) {
    }

    public enum ColumnType {
        TEXT,
        NUMBER,
        CURRENCY,
        DATE
    }
}
