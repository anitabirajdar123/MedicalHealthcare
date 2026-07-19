package com.medical.health;

import com.medical.health.dto.dashboard.ChartSeries;
import com.medical.health.dto.dashboard.DailyValueRow;
import com.medical.health.dto.dashboard.DashboardResponse;
import com.medical.health.dto.dashboard.KpiCard;
import com.medical.health.dto.dashboard.LabelCountRow;
import com.medical.health.repository.DashboardQueryRepository;
import com.medical.health.service.impl.DashboardServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DashboardServiceImplTest {

    @Mock
    private DashboardQueryRepository dashboardQueryRepository;

    private DashboardServiceImpl dashboardService;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardServiceImpl(dashboardQueryRepository);
        when(dashboardQueryRepository.sumRevenue(any(), any(), any())).thenReturn(new BigDecimal("500.00"));
        when(dashboardQueryRepository.pharmacyStockValue()).thenReturn(new BigDecimal("1200.00"));
        when(dashboardQueryRepository.occupancyByWard(any())).thenReturn(List.of(
                new LabelCountRow("ICU", 4),
                new LabelCountRow("GENERAL", 11)));
        when(dashboardQueryRepository.countActiveAdmissions(any())).thenReturn(15L);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void administratorShouldSeeTheFullDashboard() {
        authenticateAs("SUPER_ADMIN");

        DashboardResponse dashboard = dashboardService.getDashboard(null, null);

        assertEquals("SUPER_ADMIN", dashboard.role());
        assertTrue(hasKpi(dashboard, "todayRevenue"));
        assertTrue(hasKpi(dashboard, "pendingLabReports"));
        assertTrue(hasChart(dashboard, "revenueTrend"));
        assertTrue(hasChart(dashboard, "topDoctors"));
    }

    @Test
    void pharmacistShouldNotSeeRevenue() {
        authenticateAs("PHARMACIST");

        DashboardResponse dashboard = dashboardService.getDashboard(null, null);

        assertEquals("PHARMACIST", dashboard.role());
        assertTrue(hasKpi(dashboard, "pharmacyStockValue"));
        assertFalse(hasKpi(dashboard, "todayRevenue"));
        // A pharmacist dashboard must not even run the revenue query.
        verify(dashboardQueryRepository, never()).sumRevenue(any(), any(), any());
    }

    @Test
    void accountantShouldSeeFinanceWidgetsOnly() {
        authenticateAs("ACCOUNTANT");

        DashboardResponse dashboard = dashboardService.getDashboard(null, null);

        assertTrue(hasKpi(dashboard, "monthRevenue"));
        assertFalse(hasKpi(dashboard, "pendingLabReports"));
    }

    @Test
    void doctorDashboardShouldBeScopedToThatDoctor() {
        authenticateAs("DOCTOR");
        UUID doctorId = UUID.randomUUID();

        DashboardResponse dashboard = dashboardService.getDashboard(null, doctorId);

        assertTrue(hasKpi(dashboard, "myAppointmentsToday"));
        assertTrue(hasKpi(dashboard, "myAppointmentsMonth"));
        // Both the daily and month-to-date figures must be scoped to this doctor, never the whole hospital.
        verify(dashboardQueryRepository, times(2)).countAppointments(any(), eq(doctorId), any(), any());
        verify(dashboardQueryRepository, never()).countAppointments(any(), eq(null), any(), any());
    }

    @Test
    void labTechnicianShouldSeeLabWidgetsOnly() {
        authenticateAs("LAB_TECHNICIAN");

        DashboardResponse dashboard = dashboardService.getDashboard(null, null);

        assertTrue(hasKpi(dashboard, "pendingLabReports"));
        assertTrue(hasChart(dashboard, "labOrdersByStatus"));
        assertFalse(hasKpi(dashboard, "todayRevenue"));
    }

    @Test
    void highestPriorityRoleShouldWinWhenAUserHoldsSeveral() {
        authenticateAs("PHARMACIST", "HOSPITAL_ADMIN");

        assertEquals("HOSPITAL_ADMIN", dashboardService.getDashboard(null, null).role());
    }

    @Test
    void unauthenticatedCallerShouldFallBackToTheLeastPrivilegedRole() {
        SecurityContextHolder.clearContext();

        assertEquals("PATIENT", dashboardService.getDashboard(null, null).role());
    }

    @Test
    void icuOccupancyShouldBeDerivedFromWardNames() {
        authenticateAs("NURSE");

        DashboardResponse dashboard = dashboardService.getDashboard(null, null);

        assertEquals(4L, kpi(dashboard, "icuOccupied").value());
        assertEquals(15L, kpi(dashboard, "occupiedBeds").value());
    }

    @Test
    void occupancyCardsShouldStateThatCapacityIsUnknown() {
        authenticateAs("NURSE");

        DashboardResponse dashboard = dashboardService.getDashboard(null, null);

        // The absence of a bed master must be visible to the caller, not silently implied.
        assertNotNull(kpi(dashboard, "occupiedBeds").note());
        assertTrue(kpi(dashboard, "icuOccupied").note().toLowerCase().contains("capacity"));
    }

    @Test
    void trendChartShouldEmitOnePointPerDayIncludingQuietOnes() {
        authenticateAs("ACCOUNTANT");
        when(dashboardQueryRepository.revenueTrend(any(), any(), any())).thenReturn(List.of(
                new DailyValueRow(LocalDate.now(), new BigDecimal("250.00"))));

        ChartSeries trend = chart(dashboardService.getDashboard(null, null), "revenueTrend");

        assertEquals(14, trend.points().size());
        assertEquals(BigDecimal.ZERO, trend.points().get(0).value());
        assertEquals(new BigDecimal("250.00"), trend.points().get(13).value());
    }

    @Test
    void topDoctorsShouldBeLimited() {
        authenticateAs("HOSPITAL_ADMIN");

        dashboardService.getDashboard(null, null);

        verify(dashboardQueryRepository).topDoctors(any(), any(), any(), eq(5));
    }

    @Test
    void dashboardShouldCarryAGenerationTimestamp() {
        authenticateAs("HOSPITAL_ADMIN");

        DashboardResponse dashboard = dashboardService.getDashboard(null, null);

        assertNotNull(dashboard.generatedAt());
        assertTrue(dashboard.generatedAt().isBefore(Instant.now().plusSeconds(5)));
    }

    @Test
    void everyRoleShouldProduceAUsableDashboard() {
        for (String role : List.of("SUPER_ADMIN", "HOSPITAL_ADMIN", "ACCOUNTANT", "DOCTOR",
                "RECEPTIONIST", "NURSE", "PHARMACIST", "LAB_TECHNICIAN")) {
            SecurityContextHolder.clearContext();
            authenticateAs(role);

            DashboardResponse dashboard = dashboardService.getDashboard(null, UUID.randomUUID());

            assertFalse(dashboard.kpis().isEmpty(), "no KPIs for role " + role);
            assertEquals(role, dashboard.role());
        }
    }

    private void authenticateAs(String... roles) {
        var authorities = Arrays.stream(roles)
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("tester", "n/a", authorities));
    }

    private boolean hasKpi(DashboardResponse dashboard, String key) {
        return dashboard.kpis().stream().anyMatch(card -> card.key().equals(key));
    }

    private KpiCard kpi(DashboardResponse dashboard, String key) {
        return dashboard.kpis().stream()
                .filter(card -> card.key().equals(key))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing KPI: " + key));
    }

    private boolean hasChart(DashboardResponse dashboard, String key) {
        return dashboard.charts().stream().anyMatch(series -> series.key().equals(key));
    }

    private ChartSeries chart(DashboardResponse dashboard, String key) {
        return dashboard.charts().stream()
                .filter(series -> series.key().equals(key))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing chart: " + key));
    }
}
