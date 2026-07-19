package com.medical.health.service.impl;

import com.medical.health.dto.dashboard.ChartPoint;
import com.medical.health.dto.dashboard.ChartSeries;
import com.medical.health.dto.dashboard.ChartType;
import com.medical.health.dto.dashboard.DailyValueRow;
import com.medical.health.dto.dashboard.DashboardResponse;
import com.medical.health.dto.dashboard.KpiCard;
import com.medical.health.dto.dashboard.LabelCountRow;
import com.medical.health.repository.DashboardQueryRepository;
import com.medical.health.service.DashboardService;
import com.medical.health.utils.SecurityUtils;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Assembles role-tailored dashboards.
 *
 * <p>Each role sees the widgets relevant to its work rather than a filtered view of one large
 * dashboard: a pharmacist has no use for consultation revenue, and an accountant has none for
 * pending lab samples. Widgets are assembled per role so no query runs whose result is then
 * discarded.</p>
 */
@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private static final DateTimeFormatter DAY_LABEL = DateTimeFormatter.ofPattern("dd MMM");
    private static final int TREND_DAYS = 14;
    private static final int TOP_DOCTORS = 5;

    /** Highest-priority role first: a user holding several sees the most capable dashboard. */
    private static final List<String> ROLE_PRECEDENCE = List.of(
            "SUPER_ADMIN", "HOSPITAL_ADMIN", "ACCOUNTANT", "DOCTOR",
            "RECEPTIONIST", "NURSE", "PHARMACIST", "LAB_TECHNICIAN");

    private final DashboardQueryRepository dashboardQueryRepository;

    public DashboardServiceImpl(DashboardQueryRepository dashboardQueryRepository) {
        this.dashboardQueryRepository = dashboardQueryRepository;
    }

    @Override
    @Cacheable(value = "dashboard", key = "T(java.util.Objects).hash(#hospitalId, #doctorId, @dashboardServiceImpl.resolveRole())")
    public DashboardResponse getDashboard(UUID hospitalId, UUID doctorId) {
        String role = resolveRole();
        Window today = Window.today();

        List<KpiCard> kpis = new ArrayList<>();
        List<ChartSeries> charts = new ArrayList<>();

        switch (role) {
            case "DOCTOR" -> buildDoctorDashboard(kpis, charts, hospitalId, doctorId, today);
            case "ACCOUNTANT" -> buildFinanceDashboard(kpis, charts, hospitalId, today);
            case "PHARMACIST" -> buildPharmacyDashboard(kpis, hospitalId);
            case "LAB_TECHNICIAN" -> buildLabDashboard(kpis, charts, hospitalId);
            case "NURSE" -> buildWardDashboard(kpis, charts, hospitalId, today);
            case "RECEPTIONIST" -> buildFrontDeskDashboard(kpis, charts, hospitalId, today);
            default -> buildAdminDashboard(kpis, charts, hospitalId, today);
        }

        return new DashboardResponse(role, List.copyOf(kpis), List.copyOf(charts), Instant.now());
    }

    /**
     * Highest-precedence role held by the caller.
     *
     * <p>Public because the cache key expression evaluates it: the dashboard varies by role, so a
     * key that ignored the role would serve an administrator's figures to a pharmacist.</p>
     */
    public String resolveRole() {
        Set<String> roles = SecurityUtils.getCurrentRoles();
        return ROLE_PRECEDENCE.stream()
                .filter(roles::contains)
                .findFirst()
                .orElse("PATIENT");
    }

    private void buildAdminDashboard(List<KpiCard> kpis, List<ChartSeries> charts,
                                     UUID hospitalId, Window today) {
        kpis.add(KpiCard.count("todayAppointments", "Today's Appointments",
                dashboardQueryRepository.countAppointments(hospitalId, null, today.from(), today.to())));
        kpis.add(KpiCard.count("todayPatients", "Today's New Patients",
                dashboardQueryRepository.countPatientsRegistered(hospitalId, today.from(), today.to())));
        kpis.add(KpiCard.currency("todayRevenue", "Today's Revenue",
                dashboardQueryRepository.sumRevenue(hospitalId, today.from(), today.to())));
        kpis.add(KpiCard.currency("monthRevenue", "Revenue This Month",
                dashboardQueryRepository.sumRevenue(hospitalId, Window.monthToDate().from(), today.to())));
        kpis.add(KpiCard.count("opdToday", "OPD Encounters Today",
                dashboardQueryRepository.countOpdEncounters(hospitalId, today.from(), today.to())));
        kpis.addAll(occupancyKpis(hospitalId));
        kpis.add(KpiCard.count("pendingLabReports", "Lab Reports Pending",
                dashboardQueryRepository.countPendingLabOrders(hospitalId)));
        kpis.add(KpiCard.count("lowStockLines", "Inventory Lines Low",
                dashboardQueryRepository.countLowStockLines(hospitalId)));

        charts.add(revenueTrendChart(hospitalId));
        charts.add(appointmentTrendChart(hospitalId, null));
        charts.add(appointmentStatusChart(hospitalId, null));
        charts.add(wardOccupancyChart(hospitalId));
        charts.add(topDoctorsChart(hospitalId));
    }

    private void buildFinanceDashboard(List<KpiCard> kpis, List<ChartSeries> charts,
                                       UUID hospitalId, Window today) {
        kpis.add(KpiCard.currency("todayRevenue", "Today's Revenue",
                dashboardQueryRepository.sumRevenue(hospitalId, today.from(), today.to())));
        kpis.add(KpiCard.currency("monthRevenue", "Revenue This Month",
                dashboardQueryRepository.sumRevenue(hospitalId, Window.monthToDate().from(), today.to())));
        kpis.add(KpiCard.currency("pharmacyStockValue", "Pharmacy Stock Value",
                dashboardQueryRepository.pharmacyStockValue()));
        kpis.add(KpiCard.count("opdToday", "OPD Encounters Today",
                dashboardQueryRepository.countOpdEncounters(hospitalId, today.from(), today.to())));

        charts.add(revenueTrendChart(hospitalId));
        charts.add(topDoctorsChart(hospitalId));
    }

    private void buildDoctorDashboard(List<KpiCard> kpis, List<ChartSeries> charts,
                                      UUID hospitalId, UUID doctorId, Window today) {
        kpis.add(KpiCard.count("myAppointmentsToday", "My Appointments Today",
                dashboardQueryRepository.countAppointments(hospitalId, doctorId, today.from(), today.to())));
        kpis.add(KpiCard.count("myAppointmentsMonth", "My Appointments This Month",
                dashboardQueryRepository.countAppointments(hospitalId, doctorId,
                        Window.monthToDate().from(), today.to())));
        kpis.add(KpiCard.count("pendingLabReports", "Lab Reports Pending",
                dashboardQueryRepository.countPendingLabOrders(hospitalId)));
        kpis.add(KpiCard.count("admittedPatients", "Inpatients Admitted",
                dashboardQueryRepository.countActiveAdmissions(hospitalId)));

        charts.add(appointmentTrendChart(hospitalId, doctorId));
        charts.add(appointmentStatusChart(hospitalId, doctorId));
    }

    private void buildFrontDeskDashboard(List<KpiCard> kpis, List<ChartSeries> charts,
                                         UUID hospitalId, Window today) {
        kpis.add(KpiCard.count("todayAppointments", "Today's Appointments",
                dashboardQueryRepository.countAppointments(hospitalId, null, today.from(), today.to())));
        kpis.add(KpiCard.count("todayPatients", "Today's New Patients",
                dashboardQueryRepository.countPatientsRegistered(hospitalId, today.from(), today.to())));
        kpis.add(KpiCard.count("opdToday", "OPD Encounters Today",
                dashboardQueryRepository.countOpdEncounters(hospitalId, today.from(), today.to())));
        kpis.addAll(occupancyKpis(hospitalId));

        charts.add(appointmentTrendChart(hospitalId, null));
        charts.add(appointmentStatusChart(hospitalId, null));
    }

    private void buildWardDashboard(List<KpiCard> kpis, List<ChartSeries> charts,
                                    UUID hospitalId, Window today) {
        kpis.addAll(occupancyKpis(hospitalId));
        kpis.add(KpiCard.count("pendingLabReports", "Lab Reports Pending",
                dashboardQueryRepository.countPendingLabOrders(hospitalId)));
        kpis.add(KpiCard.count("opdToday", "OPD Encounters Today",
                dashboardQueryRepository.countOpdEncounters(hospitalId, today.from(), today.to())));

        charts.add(wardOccupancyChart(hospitalId));
    }

    private void buildPharmacyDashboard(List<KpiCard> kpis, UUID hospitalId) {
        kpis.add(KpiCard.currency("pharmacyStockValue", "Pharmacy Stock Value",
                dashboardQueryRepository.pharmacyStockValue()));
        kpis.add(KpiCard.count("lowStockLines", "Inventory Lines Low",
                dashboardQueryRepository.countLowStockLines(hospitalId)));
    }

    private void buildLabDashboard(List<KpiCard> kpis, List<ChartSeries> charts, UUID hospitalId) {
        kpis.add(KpiCard.count("pendingLabReports", "Lab Reports Pending",
                dashboardQueryRepository.countPendingLabOrders(hospitalId)));

        charts.add(new ChartSeries("labOrdersByStatus", "Lab Orders by Status", ChartType.PIE,
                toPoints(dashboardQueryRepository.labOrdersByStatus(hospitalId))));
    }

    /**
     * Occupancy figures.
     *
     * <p>Reported as beds <em>occupied</em>, not available: there is no bed or room master, so the
     * total capacity that "available beds" and an ICU occupancy percentage would divide by does not
     * exist. The note on each card says so rather than presenting a number that looks like capacity
     * but is not.</p>
     */
    private List<KpiCard> occupancyKpis(UUID hospitalId) {
        List<LabelCountRow> wards = dashboardQueryRepository.occupancyByWard(hospitalId);
        long icuOccupied = wards.stream()
                .filter(row -> row.label() != null && row.label().toUpperCase().contains("ICU"))
                .mapToLong(LabelCountRow::count)
                .sum();

        return List.of(
                new KpiCard("occupiedBeds", "Beds Occupied",
                        dashboardQueryRepository.countActiveAdmissions(hospitalId),
                        com.medical.health.dto.dashboard.MetricType.COUNT,
                        "Occupied only; bed capacity is not recorded, so availability cannot be derived"),
                new KpiCard("icuOccupied", "ICU Beds Occupied", icuOccupied,
                        com.medical.health.dto.dashboard.MetricType.COUNT,
                        "Occupied only; ICU capacity is not recorded, so occupancy percentage cannot be derived"));
    }

    private ChartSeries revenueTrendChart(UUID hospitalId) {
        Window window = Window.lastDays(TREND_DAYS);
        List<DailyValueRow> rows = dashboardQueryRepository.revenueTrend(hospitalId, window.from(), window.to());
        return new ChartSeries("revenueTrend", "Revenue (last %d days)".formatted(TREND_DAYS),
                ChartType.LINE, fillMissingDays(rows, TREND_DAYS));
    }

    private ChartSeries appointmentTrendChart(UUID hospitalId, UUID doctorId) {
        Window window = Window.lastDays(TREND_DAYS);
        List<DailyValueRow> rows =
                dashboardQueryRepository.appointmentTrend(hospitalId, doctorId, window.from(), window.to());
        return new ChartSeries("appointmentTrend", "Appointments (last %d days)".formatted(TREND_DAYS),
                ChartType.LINE, fillMissingDays(rows, TREND_DAYS));
    }

    private ChartSeries appointmentStatusChart(UUID hospitalId, UUID doctorId) {
        Window window = Window.monthToDate();
        return new ChartSeries("appointmentsByStatus", "Appointments by Status (month to date)", ChartType.PIE,
                toPoints(dashboardQueryRepository.appointmentsByStatus(
                        hospitalId, doctorId, window.from(), window.to())));
    }

    private ChartSeries wardOccupancyChart(UUID hospitalId) {
        return new ChartSeries("wardOccupancy", "Occupied Beds by Ward", ChartType.BAR,
                toPoints(dashboardQueryRepository.occupancyByWard(hospitalId)));
    }

    private ChartSeries topDoctorsChart(UUID hospitalId) {
        Window window = Window.monthToDate();
        return new ChartSeries("topDoctors", "Busiest Doctors (month to date)", ChartType.BAR,
                toPoints(dashboardQueryRepository.topDoctors(
                        hospitalId, window.from(), window.to(), TOP_DOCTORS)));
    }

    /**
     * Expands a sparse daily result into one point per day.
     *
     * <p>The database returns no row for a day with no activity. Plotting that directly would draw
     * a line that skips quiet days and misrepresents the trend, so absent days are filled with
     * zero.</p>
     */
    private List<ChartPoint> fillMissingDays(List<DailyValueRow> rows, int days) {
        Map<LocalDate, BigDecimal> byDay = new LinkedHashMap<>();
        rows.forEach(row -> byDay.put(row.day(), row.value()));

        List<ChartPoint> points = new ArrayList<>(days);
        LocalDate start = LocalDate.now().minusDays(days - 1L);
        for (int i = 0; i < days; i++) {
            LocalDate day = start.plusDays(i);
            points.add(new ChartPoint(day.format(DAY_LABEL), byDay.getOrDefault(day, BigDecimal.ZERO)));
        }
        return points;
    }

    private List<ChartPoint> toPoints(List<LabelCountRow> rows) {
        return rows.stream()
                .map(row -> new ChartPoint(row.label(), row.count()))
                .toList();
    }

    /**
     * A half-open instant window. The upper bound is exclusive so a record created at 23:59 on the
     * end date is still counted.
     */
    private record Window(Instant from, Instant to) {

        static Window today() {
            LocalDate today = LocalDate.now();
            return new Window(DashboardQueryRepository.startOfDay(today),
                    DashboardQueryRepository.startOfDay(today.plusDays(1)));
        }

        static Window monthToDate() {
            LocalDate today = LocalDate.now();
            return new Window(DashboardQueryRepository.startOfDay(today.withDayOfMonth(1)),
                    DashboardQueryRepository.startOfDay(today.plusDays(1)));
        }

        static Window lastDays(int days) {
            LocalDate today = LocalDate.now();
            return new Window(DashboardQueryRepository.startOfDay(today.minusDays(days - 1L)),
                    DashboardQueryRepository.startOfDay(today.plusDays(1)));
        }
    }
}
