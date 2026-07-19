package com.medical.health.report;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Renders a report as an .xlsx workbook.
 */
@Component
public class ExcelReportExporter implements ReportExporter {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final int MAX_COLUMN_WIDTH = 60 * 256;

    @Override
    public ReportFormat format() {
        return ReportFormat.EXCEL;
    }

    @Override
    public String contentType() {
        return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    }

    @Override
    public String fileExtension() {
        return "xlsx";
    }

    @Override
    public byte[] export(ReportTable table) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Report");
            int rowIndex = 0;

            rowIndex = writeHeading(sheet, table, workbook, rowIndex);
            rowIndex = writeSummary(sheet, table, workbook, rowIndex);
            writeTable(sheet, table, workbook, rowIndex);

            autoSizeColumns(sheet, table.columns().size());

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to build Excel report", ex);
        }
    }

    private int writeHeading(Sheet sheet, ReportTable table, Workbook workbook, int rowIndex) {
        CellStyle titleStyle = boldStyle(workbook, 14);
        Row titleRow = sheet.createRow(rowIndex++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue(table.title());
        titleCell.setCellStyle(titleStyle);

        if (table.description() != null) {
            sheet.createRow(rowIndex++).createCell(0).setCellValue(table.description());
        }
        sheet.createRow(rowIndex++).createCell(0).setCellValue(periodLabel(table));
        return rowIndex + 1;
    }

    private int writeSummary(Sheet sheet, ReportTable table, Workbook workbook, int rowIndex) {
        if (table.summary() == null || table.summary().isEmpty()) {
            return rowIndex;
        }
        CellStyle labelStyle = boldStyle(workbook, 11);
        for (ReportTable.ReportSummaryItem item : table.summary()) {
            Row row = sheet.createRow(rowIndex++);
            Cell label = row.createCell(0);
            label.setCellValue(item.label());
            label.setCellStyle(labelStyle);
            writeValue(row.createCell(1), item.value());
        }
        return rowIndex + 1;
    }

    private void writeTable(Sheet sheet, ReportTable table, Workbook workbook, int rowIndex) {
        CellStyle headerStyle = headerStyle(workbook);
        Row headerRow = sheet.createRow(rowIndex++);
        List<ReportTable.ReportColumn> columns = table.columns();
        for (int i = 0; i < columns.size(); i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(columns.get(i).label());
            cell.setCellStyle(headerStyle);
        }

        for (List<Object> dataRow : table.rows()) {
            Row row = sheet.createRow(rowIndex++);
            for (int i = 0; i < dataRow.size(); i++) {
                writeValue(row.createCell(i), dataRow.get(i));
            }
        }
    }

    /**
     * Writes numbers as numbers so the workbook stays sortable and summable in Excel.
     */
    private void writeValue(Cell cell, Object value) {
        switch (value) {
            case null -> cell.setBlank();
            case Number number -> cell.setCellValue(number.doubleValue());
            case LocalDate date -> cell.setCellValue(date.format(DATE_FORMAT));
            default -> cell.setCellValue(value.toString());
        }
    }

    private CellStyle headerStyle(Workbook workbook) {
        CellStyle style = boldStyle(workbook, 11);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.LEFT);
        return style;
    }

    private CellStyle boldStyle(Workbook workbook, int fontHeight) {
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) fontHeight);
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        return style;
    }

    private void autoSizeColumns(Sheet sheet, int columnCount) {
        for (int i = 0; i < Math.max(columnCount, 2); i++) {
            sheet.autoSizeColumn(i);
            // Auto-sizing can produce very wide columns from long text; cap it for readability.
            if (sheet.getColumnWidth(i) > MAX_COLUMN_WIDTH) {
                sheet.setColumnWidth(i, MAX_COLUMN_WIDTH);
            }
        }
    }

    private String periodLabel(ReportTable table) {
        if (table.fromDate() == null || table.toDate() == null) {
            return "Snapshot as at " + LocalDate.now().format(DATE_FORMAT);
        }
        return "Period: %s to %s".formatted(table.fromDate().format(DATE_FORMAT), table.toDate().format(DATE_FORMAT));
    }
}
