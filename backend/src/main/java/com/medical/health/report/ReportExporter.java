package com.medical.health.report;

/**
 * Renders a {@link ReportTable} into a downloadable document.
 *
 * <p>Adding a format means adding an implementation; the service resolves exporters by
 * {@link #format()} and no report has to change.</p>
 */
public interface ReportExporter {

    ReportFormat format();

    /**
     * @return the rendered document bytes
     */
    byte[] export(ReportTable table);

    /**
     * @return MIME type for the {@code Content-Type} header
     */
    String contentType();

    /**
     * @return file extension, without the dot, for the download filename
     */
    String fileExtension();
}
