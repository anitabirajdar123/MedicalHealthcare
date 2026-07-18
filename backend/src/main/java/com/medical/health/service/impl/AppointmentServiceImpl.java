package com.medical.health.service.impl;

import com.medical.health.dto.AppointmentRequest;
import com.medical.health.dto.AppointmentResponse;
import com.medical.health.dto.AppointmentRescheduleRequest;
import com.medical.health.dto.AppointmentStatusRequest;
import com.medical.health.entity.Appointment;
import com.medical.health.entity.Doctor;
import com.medical.health.entity.Patient;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.repository.AppointmentRepository;
import com.medical.health.repository.DoctorRepository;
import com.medical.health.repository.PatientRepository;
import com.medical.health.service.AppointmentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    public AppointmentServiceImpl(AppointmentRepository appointmentRepository, PatientRepository patientRepository, DoctorRepository doctorRepository) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
    }

    @Override
    @Transactional
    public AppointmentResponse createAppointment(AppointmentRequest request) {
        Patient patient = patientRepository.findById(request.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        Doctor doctor = doctorRepository.findById(request.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found"));

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentTime(request.appointmentTime());
        appointment.setStatus(request.status() == null ? "PENDING" : request.status());
        appointment.setNotes(request.notes());

        Appointment saved = appointmentRepository.save(appointment);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public AppointmentResponse rescheduleAppointment(UUID appointmentId, AppointmentRescheduleRequest request) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        appointment.setAppointmentTime(request.appointmentTime());
        appointment.setStatus("RESCHEDULED");
        return mapToResponse(appointmentRepository.save(appointment));
    }

    @Override
    @Transactional
    public AppointmentResponse updateAppointmentStatus(UUID appointmentId, AppointmentStatusRequest request) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        if ("CANCELLED".equalsIgnoreCase(request.status())) {
            throw new BadRequestException("Use cancel endpoint for cancellation");
        }
        appointment.setStatus(request.status().toUpperCase());
        return mapToResponse(appointmentRepository.save(appointment));
    }

    @Override
    @Transactional
    public void cancelAppointment(UUID appointmentId) {
        Appointment appointment = findAppointmentOrThrow(appointmentId);
        appointment.setStatus("CANCELLED");
        appointmentRepository.save(appointment);
    }

    private Appointment findAppointmentOrThrow(UUID appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found"));
    }

    private AppointmentResponse mapToResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getPatient().getId(),
                appointment.getDoctor().getId(),
                appointment.getAppointmentTime(),
                appointment.getStatus(),
                appointment.getNotes(),
                appointment.getCreatedAt(),
                appointment.getUpdatedAt()
        );
    }
}
