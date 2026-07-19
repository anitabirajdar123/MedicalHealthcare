package com.medical.health.report;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Renders a report as a PDF.
 *
 * <p>Landscape A4 is used because operational reports are wide; portrait would clip columns on
 * the larger tables.</p>
 */
@Component
public class PdfReportExporter implements ReportExporter {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final Font TITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font SUBTITLE_FONT = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
    private static final Font SUMMARY_LABEL_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font HEADER_FONT = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
    private static final Font CELL_FONT = FontFactory.getFont(FontFactory.HELVETICA, 9);
    private static final Color HEADER_BACKGROUND = new Color(55, 71, 79);

    @Override
    public ReportFormat format() {
        return ReportFormat.PDF;
    }

    @Override
    public String contentType() {
        return "application/pdf";
    }

    @Override
    public String fileExtension() {
        return "pdf";
    }

    @Override
    public byte[] export(ReportTable table) {
        Document document = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            document.add(new Paragraph(table.title(), TITLE_FONT));
            if (table.description() != null) {
                document.add(new Paragraph(table.description(), SUBTITLE_FONT));
            }
            document.add(new Paragraph(periodLabel(table), SUBTITLE_FONT));
            document.add(new Paragraph(" "));

            addSummary(document, table);
            document.add(buildTable(table));

            document.close();
            return out.toByteArray();
        } catch (DocumentException ex) {
            throw new IllegalStateException("Failed to build PDF report", ex);
        }
    }

    private void addSummary(Document document, ReportTable table) throws DocumentException {
        if (table.summary() == null || table.summary().isEmpty()) {
            return;
        }
        for (ReportTable.ReportSummaryItem item : table.summary()) {
            Paragraph line = new Paragraph();
            line.add(new Phrase(item.label() + ": ", SUMMARY_LABEL_FONT));
            line.add(new Phrase(formatValue(item.value(), item.type()), CELL_FONT));
            document.add(line);
        }
        document.add(new Paragraph(" "));
    }

    private PdfPTable buildTable(ReportTable table) throws DocumentException {
        List<ReportTable.ReportColumn> columns = table.columns();
        PdfPTable pdfTable = new PdfPTable(columns.size());
        pdfTable.setWidthPercentage(100);
        pdfTable.setHeaderRows(1);

        for (ReportTable.ReportColumn column : columns) {
            PdfPCell cell = new PdfPCell(new Phrase(column.label(), HEADER_FONT));
            cell.setBackgroundColor(HEADER_BACKGROUND);
            cell.setPadding(5);
            cell.setHorizontalAlignment(alignmentFor(column.type()));
            pdfTable.addCell(cell);
        }

        if (table.rows().isEmpty()) {
            PdfPCell empty = new PdfPCell(new Phrase("No data for the selected period", CELL_FONT));
            empty.setColspan(columns.size());
            empty.setPadding(8);
            empty.setHorizontalAlignment(Element.ALIGN_CENTER);
            pdfTable.addCell(empty);
            return pdfTable;
        }

        for (List<Object> row : table.rows()) {
            for (int i = 0; i < row.size(); i++) {
                ReportTable.ColumnType type = columns.get(i).type();
                PdfPCell cell = new PdfPCell(new Phrase(formatValue(row.get(i), type), CELL_FONT));
                cell.setPadding(4);
                cell.setHorizontalAlignment(alignmentFor(type));
                pdfTable.addCell(cell);
            }
        }
        return pdfTable;
    }

    /** Numeric columns are right-aligned so figures line up on the decimal point. */
    private int alignmentFor(ReportTable.ColumnType type) {
        return switch (type) {
            case NUMBER, CURRENCY -> Element.ALIGN_RIGHT;
            case DATE -> Element.ALIGN_CENTER;
            case TEXT -> Element.ALIGN_LEFT;
        };
    }

    private String formatValue(Object value, ReportTable.ColumnType type) {
        if (value == null) {
            return "";
        }
        if (type == ReportTable.ColumnType.CURRENCY && value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue()).setScale(2, RoundingMode.HALF_UP).toPlainString();
        }
        if (value instanceof LocalDate date) {
            return date.format(DATE_FORMAT);
        }
        return value.toString();
    }

    private String periodLabel(ReportTable table) {
        if (table.fromDate() == null || table.toDate() == null) {
            return "Snapshot as at " + LocalDate.now().format(DATE_FORMAT);
        }
        return "Period: %s to %s".formatted(table.fromDate().format(DATE_FORMAT), table.toDate().format(DATE_FORMAT));
    }
}
