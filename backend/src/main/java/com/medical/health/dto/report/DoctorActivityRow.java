package com.medical.health.dto.report;

/** Appointment workload for one doctor over the reporting period. */
public record DoctorActivityRow(
        String doctorName,
        String specialization,
        long appointmentCount,
        long completedCount,
        Double consultationFee) {
}
