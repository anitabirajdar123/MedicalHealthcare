package com.medical.health.service;

import com.medical.health.dto.AppointmentRequest;
import com.medical.health.dto.AppointmentResponse;
import com.medical.health.dto.AppointmentRescheduleRequest;
import com.medical.health.dto.AppointmentStatusRequest;

import java.util.UUID;

public interface AppointmentService {
    AppointmentResponse createAppointment(AppointmentRequest request);

    AppointmentResponse rescheduleAppointment(UUID appointmentId, AppointmentRescheduleRequest request);

    AppointmentResponse updateAppointmentStatus(UUID appointmentId, AppointmentStatusRequest request);

    void cancelAppointment(UUID appointmentId);
}
