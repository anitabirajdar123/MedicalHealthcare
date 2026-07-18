package com.medical.health;

import com.medical.health.dto.EmrVisitRequest;
import com.medical.health.dto.EmrVisitResponse;
import com.medical.health.entity.Appointment;
import com.medical.health.entity.EmrVisit;
import com.medical.health.entity.Patient;
import com.medical.health.repository.AppointmentRepository;
import com.medical.health.repository.EmrVisitRepository;
import com.medical.health.service.impl.EmrServiceImpl;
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
class EmrServiceImplTest {

    @Mock
    private EmrVisitRepository emrVisitRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private EmrServiceImpl emrService;

    @Test
    void createVisitShouldReturnResponse() {
        EmrVisitRequest request = new EmrVisitRequest(
                UUID.randomUUID(),
                "Fever",
                "Influenza",
                "Temp 38.5",
                "Patient advised rest"
        );

        Appointment appointment = new Appointment();
        appointment.setId(UUID.randomUUID());
        appointment.setPatient(new Patient());

        when(appointmentRepository.findById(any())).thenReturn(Optional.of(appointment));
        when(emrVisitRepository.save(any(EmrVisit.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EmrVisitResponse response = emrService.createVisit(request);

        assertNotNull(response);
        assertEquals("Fever", response.symptoms());
    }
}
