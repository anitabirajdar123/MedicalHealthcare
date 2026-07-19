package com.medical.health.service;

import com.medical.health.dto.dashboard.DashboardResponse;

import java.util.UUID;

public interface DashboardService {

    /**
     * Builds the dashboard for the currently authenticated user, tailored to their highest-priority
     * role.
     *
     * @param hospitalId restricts figures to one hospital, or {@code null} for all
     * @param doctorId   for a doctor dashboard, the doctor whose own workload is shown
     */
    DashboardResponse getDashboard(UUID hospitalId, UUID doctorId);
}
