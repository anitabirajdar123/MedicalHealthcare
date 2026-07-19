package com.medical.health;

import com.medical.health.dto.report.DoctorActivityRow;
import com.medical.health.dto.report.InventoryValuationRow;
import com.medical.health.dto.report.PharmacyStockRow;
import com.medical.health.dto.report.RevenueRow;
import com.medical.health.exception.BadRequestException;
import com.medical.health.report.ExcelReportExporter;
import com.medical.health.report.PdfReportExporter;
import com.medical.health.report.ReportFormat;
import com.medical.health.report.ReportTable;
import com.medical.health.report.ReportType;
import com.medical.health.repository.ReportQueryRepository;
import com.medical.health.service.ReportService;
import com.medical.health.service.impl.ReportServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReportServiceImplTest {

    @Mock
    private ReportQueryRepository reportQueryRepository;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportServiceImpl(reportQueryRepository,
                List.of(new ExcelReportExporter(), new PdfReportExporter()));
    }

    @Test
    void revenueReportShouldTotalAcrossStatuses() {
        when(reportQueryRepository.revenueByStatus(any(), any(), any())).thenReturn(List.of(
                new RevenueRow("PAID", 3, new BigDecimal("300.00")),
                new RevenueRow("PENDING", 1, new BigDecimal("100.00"))));

        ReportTable table = reportService.generate(ReportType.REVENUE, null,
                LocalDate.of(2026, 7, 1), LocalDate.of(2026, 7, 31));

        assertEquals(2, table.rows().size());
        assertEquals(new BigDecimal("400.00"), summaryValue(table, "Total revenue"));
        assertEquals(4L, summaryValue(table, "Total invoices"));
        assertEquals(new BigDecimal("100.00"), summaryValue(table, "Average invoice"));
    }

    @Test
    void revenueReportShouldNotDivideByZeroWhenThereIsNoData() {
        when(reportQueryRepository.revenueByStatus(any(), any(), any())).thenReturn(List.of());

        ReportTable table = reportService.generate(ReportType.REVENUE, null, null, null);

        assertEquals(BigDecimal.ZERO, summaryValue(table, "Average invoice"));
        assertTrue(table.rows().isEmpty());
    }

    @Test
    void doctorReportShouldValueOnlyCompletedAppointments() {
        when(reportQueryRepository.doctorActivity(any(), any(), any())).thenReturn(List.of(
                new DoctorActivityRow("Asha Rao", "CARDIOLOGY", 10, 6, 500.0)));

        ReportTable table = reportService.generate(ReportType.DOCTOR, null, null, null);

        // 6 completed x 500 fee = 3000, not 10 x 500.
        assertEquals(0, new BigDecimal("3000.0").compareTo((BigDecimal) table.rows().get(0).get(4)));
    }

    @Test
    void doctorReportShouldTolerateAMissingConsultationFee() {
        when(reportQueryRepository.doctorActivity(any(), any(), any())).thenReturn(List.of(
                new DoctorActivityRow("No Fee", "GENERAL", 4, 2, null)));

        ReportTable table = reportService.generate(ReportType.DOCTOR, null, null, null);

        assertEquals(0, BigDecimal.ZERO.compareTo((BigDecimal) table.rows().get(0).get(4)));
    }

    @Test
    void inventoryReportShouldFlagLinesAtOrBelowReorderLevel() {
        when(reportQueryRepository.inventoryValuation(any())).thenReturn(List.of(
                new InventoryValuationRow("GLV-001", "Gloves", "Central", 5, new BigDecimal("2.00"), 20),
                new InventoryValuationRow("MSK-001", "Masks", "Central", 500, new BigDecimal("1.00"), 50)));

        ReportTable table = reportService.generate(ReportType.INVENTORY, null, null, null);

        assertEquals("YES", table.rows().get(0).get(7));
        assertEquals("NO", table.rows().get(1).get(7));
        assertEquals(new BigDecimal("510.00"), summaryValue(table, "Total inventory value"));
        assertEquals(1L, summaryValue(table, "Lines at or below reorder level"));
    }

    @Test
    void pharmacyReportShouldTolerateNullQuantitiesAndPrices() {
        when(reportQueryRepository.pharmacyStock()).thenReturn(List.of(
                new PharmacyStockRow("Paracetamol", "500mg", 100, 2.5),
                new PharmacyStockRow("Unpriced", "10mg", null, null)));

        ReportTable table = reportService.generate(ReportType.PHARMACY, null, null, null);

        assertEquals(2, table.rows().size());
        assertEquals(0, new BigDecimal("250.0").compareTo((BigDecimal) summaryValue(table, "Total stock value")));
    }

    @Test
    void snapshotReportsShouldCarryNoPeriod() {
        when(reportQueryRepository.pharmacyStock()).thenReturn(List.of());

        ReportTable table = reportService.generate(ReportType.PHARMACY, null,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31));

        assertEquals(null, table.fromDate());
        assertEquals(null, table.toDate());
    }

    @Test
    void endDateBeforeStartDateShouldBeRejected() {
        assertThrows(BadRequestException.class, () -> reportService.generate(ReportType.REVENUE, null,
                LocalDate.of(2026, 7, 31), LocalDate.of(2026, 7, 1)));
    }

    @Test
    void excessivelyLongPeriodShouldBeRejected() {
        assertThrows(BadRequestException.class, () -> reportService.generate(ReportType.REVENUE, null,
                LocalDate.of(2020, 1, 1), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void periodShouldDefaultToTheCurrentMonthToDate() {
        when(reportQueryRepository.revenueByStatus(any(), any(), any())).thenReturn(List.of());

        ReportTable table = reportService.generate(ReportType.REVENUE, null, null, null);

        assertEquals(LocalDate.now().withDayOfMonth(1), table.fromDate());
        assertEquals(LocalDate.now(), table.toDate());
    }

    @Test
    void excelExportShouldProduceAValidXlsxDocument() {
        when(reportQueryRepository.revenueByStatus(any(), any(), any())).thenReturn(List.of(
                new RevenueRow("PAID", 2, new BigDecimal("200.00"))));

        ReportService.ExportedReport report = reportService.export(
                ReportType.REVENUE, ReportFormat.EXCEL, null, null, null);

        assertTrue(report.filename().endsWith(".xlsx"));
        assertTrue(report.content().length > 0);
        // xlsx files are ZIP containers: check the PK magic bytes.
        assertEquals('P', (char) report.content()[0]);
        assertEquals('K', (char) report.content()[1]);
    }

    @Test
    void pdfExportShouldProduceAValidPdfDocument() {
        when(reportQueryRepository.revenueByStatus(any(), any(), any())).thenReturn(List.of(
                new RevenueRow("PAID", 2, new BigDecimal("200.00"))));

        ReportService.ExportedReport report = reportService.export(
                ReportType.REVENUE, ReportFormat.PDF, null, null, null);

        assertTrue(report.filename().endsWith(".pdf"));
        assertEquals("application/pdf", report.contentType());
        assertEquals("%PDF", new String(report.content(), 0, 4));
    }

    @Test
    void emptyReportShouldStillExportCleanly() {
        when(reportQueryRepository.revenueByStatus(any(), any(), any())).thenReturn(List.of());

        assertTrue(reportService.export(ReportType.REVENUE, ReportFormat.PDF, null, null, null).content().length > 0);
        assertTrue(reportService.export(ReportType.REVENUE, ReportFormat.EXCEL, null, null, null).content().length > 0);
    }

    @Test
    void jsonIsNotADownloadFormat() {
        assertThrows(BadRequestException.class,
                () -> reportService.export(ReportType.REVENUE, ReportFormat.JSON, null, null, null));
    }

    @Test
    void everyReportTypeShouldBuildWithoutData() {
        for (ReportType type : ReportType.values()) {
            ReportTable table = reportService.generate(type, null, null, null);
            assertTrue(table.title() != null && !table.columns().isEmpty(), "incomplete report: " + type);
            assertTrue(table.generatedAt().isBefore(Instant.now().plusSeconds(5)));
        }
    }

    private Object summaryValue(ReportTable table, String label) {
        return table.summary().stream()
                .filter(item -> item.label().equals(label))
                .findFirst()
                .orElseThrow()
                .value();
    }
}
