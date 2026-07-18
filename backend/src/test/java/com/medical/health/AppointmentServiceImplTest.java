package com.medical.health;

import com.medical.health.dto.AppointmentRequest;
import com.medical.health.dto.AppointmentResponse;
import com.medical.health.dto.AppointmentRescheduleRequest;
import com.medical.health.dto.AppointmentStatusRequest;
import com.medical.health.entity.Appointment;
import com.medical.health.entity.Doctor;
import com.medical.health.entity.Patient;
import com.medical.health.repository.AppointmentRepository;
import com.medical.health.repository.DoctorRepository;
import com.medical.health.repository.PatientRepository;
import com.medical.health.service.impl.AppointmentServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceImplTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private DoctorRepository doctorRepository;

    @InjectMocks
    private AppointmentServiceImpl appointmentService;

    @Test
    void createAppointmentShouldReturnResponse() {
        AppointmentRequest request = new AppointmentRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                LocalDateTime.now().plusDays(1),
                "PENDING",
                "Walk-in"
        );

        Patient patient = new Patient();
        patient.setId(UUID.randomUUID());
        Doctor doctor = new Doctor();
        doctor.setId(UUID.randomUUID());

        when(patientRepository.findById(any())).thenReturn(Optional.of(patient));
        when(doctorRepository.findById(any())).thenReturn(Optional.of(doctor));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AppointmentResponse response = appointmentService.createAppointment(request);

        assertNotNull(response);
        assertEquals("PENDING", response.status());
    }

    @Test
    void rescheduleAppointmentShouldUpdateTimeAndStatus() {
        Appointment appointment = new Appointment();
        appointment.setId(UUID.randomUUID());
        appointment.setPatient(new Patient());
        appointment.setDoctor(new Doctor());
        appointment.setAppointmentTime(LocalDateTime.now());
        appointment.setStatus("PENDING");

        when(appointmentRepository.findById(any())).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AppointmentResponse response = appointmentService.rescheduleAppointment(appointment.getId(), new AppointmentRescheduleRequest(LocalDateTime.now().plusDays(1)));

        assertEquals("RESCHEDULED", response.status());
    }

    @Test
    void updateAppointmentStatusShouldChangeStatus() {
        Appointment appointment = new Appointment();
        appointment.setId(UUID.randomUUID());
        appointment.setPatient(new Patient());
        appointment.setDoctor(new Doctor());
        appointment.setAppointmentTime(LocalDateTime.now());
        appointment.setStatus("PENDING");

        when(appointmentRepository.findById(any())).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AppointmentResponse response = appointmentService.updateAppointmentStatus(appointment.getId(), new AppointmentStatusRequest("CONFIRMED"));

        assertEquals("CONFIRMED", response.status());
    }
}
