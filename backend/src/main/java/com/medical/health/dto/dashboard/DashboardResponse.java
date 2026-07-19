package com.medical.health.dto.dashboard;

import java.time.Instant;
import java.util.List;

/**
 * A role-tailored dashboard.
 *
 * @param role        the role the dashboard was built for
 * @param kpis        headline figures, ordered for display
 * @param charts      chart series, ordered for display
 * @param generatedAt when the figures were computed; may be older than the request because
 *                    dashboards are cached
 */
public record DashboardResponse(
        String role,
        List<KpiCard> kpis,
        List<ChartSeries> charts,
        Instant generatedAt) {
}
