package com.medical.health.service.impl;

import com.medical.health.dto.report.DoctorActivityRow;
import com.medical.health.dto.report.InventoryValuationRow;
import com.medical.health.dto.report.LabActivityRow;
import com.medical.health.dto.report.PatientRegistrationRow;
import com.medical.health.dto.report.PharmacyStockRow;
import com.medical.health.dto.report.RevenueRow;
import com.medical.health.dto.report.StatusCountRow;
import com.medical.health.exception.BadRequestException;
import com.medical.health.report.ReportExporter;
import com.medical.health.report.ReportFormat;
import com.medical.health.report.ReportTable;
import com.medical.health.report.ReportTable.ColumnType;
import com.medical.health.report.ReportTable.ReportColumn;
import com.medical.health.report.ReportTable.ReportSummaryItem;
import com.medical.health.report.ReportType;
import com.medical.health.repository.ReportQueryRepository;
import com.medical.health.service.ReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Builds every report into the shared {@link ReportTable} shape and hands it to an exporter when a
 * document is requested.
 */
@Service
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final DateTimeFormatter FILENAME_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final int MAX_RANGE_DAYS = 366;

    private final ReportQueryRepository reportQueryRepository;
    private final Map<ReportFormat, ReportExporter> exporters = new EnumMap<>(ReportFormat.class);

    public ReportServiceImpl(ReportQueryRepository reportQueryRepository, List<ReportExporter> exporterList) {
        this.reportQueryRepository = reportQueryRepository;
        exporterList.forEach(exporter -> exporters.put(exporter.format(), exporter));
    }

    @Override
    public ReportTable generate(ReportType type, UUID hospitalId, LocalDate from, LocalDate to) {
        return switch (type) {
            case REVENUE -> revenueReport(hospitalId, from, to);
            case PATIENT -> patientReport(hospitalId, from, to);
            case DOCTOR -> doctorReport(hospitalId, from, to);
            case APPOINTMENT -> appointmentReport(hospitalId, from, to);
            case LABORATORY -> laboratoryReport(hospitalId, from, to);
            case PHARMACY -> pharmacyReport();
            case INVENTORY -> inventoryReport(hospitalId);
        };
    }

    @Override
    public ExportedReport export(ReportType type, ReportFormat format, UUID hospitalId,
                                 LocalDate from, LocalDate to) {
        if (format == ReportFormat.JSON) {
            throw new BadRequestException("JSON reports are returned by the data endpoint, not as a download");
        }
        ReportExporter exporter = exporters.get(format);
        if (exporter == null) {
            throw new BadRequestException("No exporter available for format " + format);
        }

        ReportTable table = generate(type, hospitalId, from, to);
        String filename = "%s-report-%s.%s".formatted(
                type.name().toLowerCase(),
                LocalDate.now().format(FILENAME_DATE),
                exporter.fileExtension());

        return new ExportedReport(filename, exporter.contentType(), exporter.export(table));
    }

    private ReportTable revenueReport(UUID hospitalId, LocalDate from, LocalDate to) {
        DateRange range = DateRange.of(from, to);
        List<RevenueRow> rows = reportQueryRepository.revenueByStatus(hospitalId, range.from(), range.to());

        BigDecimal total = rows.stream()
                .map(RevenueRow::totalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long invoices = rows.stream().mapToLong(RevenueRow::invoiceCount).sum();

        return new ReportTable(
                "Revenue Report",
                "Billed amounts grouped by invoice status",
                List.of(ReportColumn.text("Status"), ReportColumn.number("Invoices"), ReportColumn.currency("Amount")),
                rows.stream().map(r -> row(r.status(), r.invoiceCount(), r.totalAmount())).toList(),
                List.of(new ReportSummaryItem("Total revenue", total, ColumnType.CURRENCY),
                        new ReportSummaryItem("Total invoices", invoices, ColumnType.NUMBER),
                        new ReportSummaryItem("Average invoice", average(total, invoices), ColumnType.CURRENCY)),
                range.fromDate(), range.toDate(), Instant.now());
    }

    private ReportTable patientReport(UUID hospitalId, LocalDate from, LocalDate to) {
        DateRange range = DateRange.of(from, to);
        List<PatientRegistrationRow> rows =
                reportQueryRepository.patientRegistrations(hospitalId, range.from(), range.to());
        long total = rows.stream().mapToLong(PatientRegistrationRow::patientCount).sum();

        return new ReportTable(
                "Patient Registration Report",
                "New patient registrations grouped by gender",
                List.of(ReportColumn.text("Gender"), ReportColumn.number("Patients")),
                rows.stream().map(r -> row(r.gender(), r.patientCount())).toList(),
                List.of(new ReportSummaryItem("Total registrations", total, ColumnType.NUMBER)),
                range.fromDate(), range.toDate(), Instant.now());
    }

    private ReportTable doctorReport(UUID hospitalId, LocalDate from, LocalDate to) {
        DateRange range = DateRange.of(from, to);
        List<DoctorActivityRow> rows = reportQueryRepository.doctorActivity(hospitalId, range.from(), range.to());

        long appointments = rows.stream().mapToLong(DoctorActivityRow::appointmentCount).sum();
        long completed = rows.stream().mapToLong(DoctorActivityRow::completedCount).sum();

        List<List<Object>> data = rows.stream()
                .map(r -> row(
                        r.doctorName(),
                        r.specialization(),
                        r.appointmentCount(),
                        r.completedCount(),
                        // Indicative consultation revenue: completed appointments at the listed fee.
                        BigDecimal.valueOf(r.consultationFee() == null ? 0d : r.consultationFee())
                                .multiply(BigDecimal.valueOf(r.completedCount()))))
                .toList();

        return new ReportTable(
                "Doctor Activity Report",
                "Appointment workload per doctor, with indicative consultation revenue",
                List.of(ReportColumn.text("Doctor"), ReportColumn.text("Specialization"),
                        ReportColumn.number("Appointments"), ReportColumn.number("Completed"),
                        ReportColumn.currency("Consultation Revenue")),
                data,
                List.of(new ReportSummaryItem("Total appointments", appointments, ColumnType.NUMBER),
                        new ReportSummaryItem("Completed", completed, ColumnType.NUMBER),
                        new ReportSummaryItem("Doctors active", rows.size(), ColumnType.NUMBER)),
                range.fromDate(), range.toDate(), Instant.now());
    }

    private ReportTable appointmentReport(UUID hospitalId, LocalDate from, LocalDate to) {
        DateRange range = DateRange.of(from, to);
        List<StatusCountRow> rows = reportQueryRepository.appointmentsByStatus(hospitalId, range.from(), range.to());
        long total = rows.stream().mapToLong(StatusCountRow::count).sum();

        return new ReportTable(
                "Appointment Report",
                "Appointments grouped by status",
                List.of(ReportColumn.text("Status"), ReportColumn.number("Appointments")),
                rows.stream().map(r -> row(r.status(), r.count())).toList(),
                List.of(new ReportSummaryItem("Total appointments", total, ColumnType.NUMBER)),
                range.fromDate(), range.toDate(), Instant.now());
    }

    private ReportTable laboratoryReport(UUID hospitalId, LocalDate from, LocalDate to) {
        DateRange range = DateRange.of(from, to);
        List<LabActivityRow> rows = reportQueryRepository.labActivity(hospitalId, range.from(), range.to());

        long total = rows.stream().mapToLong(LabActivityRow::orderCount).sum();
        long pending = rows.stream()
                .filter(row -> !"COMPLETED".equalsIgnoreCase(row.status()))
                .mapToLong(LabActivityRow::orderCount)
                .sum();

        return new ReportTable(
                "Laboratory Report",
                "Lab orders grouped by test and status",
                List.of(ReportColumn.text("Test"), ReportColumn.text("Status"), ReportColumn.number("Orders")),
                rows.stream().map(r -> row(r.testName(), r.status(), r.orderCount())).toList(),
                List.of(new ReportSummaryItem("Total orders", total, ColumnType.NUMBER),
                        new ReportSummaryItem("Not yet completed", pending, ColumnType.NUMBER)),
                range.fromDate(), range.toDate(), Instant.now());
    }

    private ReportTable pharmacyReport() {
        List<PharmacyStockRow> rows = reportQueryRepository.pharmacyStock();

        List<List<Object>> data = new ArrayList<>();
        BigDecimal totalValue = BigDecimal.ZERO;
        for (PharmacyStockRow row : rows) {
            BigDecimal value = stockValue(row);
            totalValue = totalValue.add(value);
            data.add(row(row.name(), row.dosage(), row.stockQuantity(), row.price(), value));
        }

        return new ReportTable(
                "Pharmacy Stock Report",
                "Current medicine holdings and their value",
                List.of(ReportColumn.text("Medicine"), ReportColumn.text("Dosage"), ReportColumn.number("Quantity"),
                        ReportColumn.currency("Unit Price"), ReportColumn.currency("Stock Value")),
                data,
                List.of(new ReportSummaryItem("Medicines", rows.size(), ColumnType.NUMBER),
                        new ReportSummaryItem("Total stock value", totalValue, ColumnType.CURRENCY)),
                null, null, Instant.now());
    }

    private ReportTable inventoryReport(UUID hospitalId) {
        List<InventoryValuationRow> rows = reportQueryRepository.inventoryValuation(hospitalId);

        List<List<Object>> data = new ArrayList<>();
        BigDecimal totalValue = BigDecimal.ZERO;
        long lowStockCount = 0;
        for (InventoryValuationRow row : rows) {
            BigDecimal value = row.unitCost().multiply(BigDecimal.valueOf(row.quantityOnHand()));
            totalValue = totalValue.add(value);
            boolean low = row.quantityOnHand() <= row.reorderLevel();
            if (low) {
                lowStockCount++;
            }
            data.add(row(row.itemCode(), row.itemName(), row.warehouseName(), row.quantityOnHand(),
                    row.reorderLevel(), row.unitCost(), value, low ? "YES" : "NO"));
        }

        return new ReportTable(
                "Inventory Valuation Report",
                "On-hand quantities and value derived from the stock ledger",
                List.of(ReportColumn.text("Item Code"), ReportColumn.text("Item"), ReportColumn.text("Warehouse"),
                        ReportColumn.number("On Hand"), ReportColumn.number("Reorder Level"),
                        ReportColumn.currency("Unit Cost"), ReportColumn.currency("Value"),
                        ReportColumn.text("Low Stock")),
                data,
                List.of(new ReportSummaryItem("Stock lines", rows.size(), ColumnType.NUMBER),
                        new ReportSummaryItem("Total inventory value", totalValue, ColumnType.CURRENCY),
                        new ReportSummaryItem("Lines at or below reorder level", lowStockCount, ColumnType.NUMBER)),
                null, null, Instant.now());
    }

    /**
     * Builds a report row.
     *
     * <p>Deliberately not {@code List.of}, which throws on null elements: report data legitimately
     * contains nulls (an unpriced medicine, a doctor with no recorded specialization) and a report
     * must render those as blanks rather than fail.</p>
     */
    private static List<Object> row(Object... values) {
        return Collections.unmodifiableList(Arrays.asList(values));
    }

    private BigDecimal stockValue(PharmacyStockRow row) {
        double price = row.price() == null ? 0d : row.price();
        int quantity = row.stockQuantity() == null ? 0 : row.stockQuantity();
        return BigDecimal.valueOf(price).multiply(BigDecimal.valueOf(quantity));
    }

    private BigDecimal average(BigDecimal total, long count) {
        return count == 0 ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(count), 2, java.math.RoundingMode.HALF_UP);
    }

    /**
     * Validated reporting period, converted to the half-open instant range the queries use.
     *
     * <p>The upper bound is exclusive and set to the day after {@code to}, so the whole of the end
     * date is included regardless of the time of day a record was created.</p>
     */
    private record DateRange(LocalDate fromDate, LocalDate toDate, Instant from, Instant to) {

        static DateRange of(LocalDate from, LocalDate to) {
            LocalDate start = from == null ? LocalDate.now().withDayOfMonth(1) : from;
            LocalDate end = to == null ? LocalDate.now() : to;

            if (end.isBefore(start)) {
                throw new BadRequestException("End date must not be before start date");
            }
            if (start.plusDays(MAX_RANGE_DAYS).isBefore(end)) {
                throw new BadRequestException(
                        "Reporting period must not exceed %d days".formatted(MAX_RANGE_DAYS));
            }

            return new DateRange(start, end,
                    start.atStartOfDay(ZoneOffset.UTC).toInstant(),
                    end.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant());
        }
    }
}
