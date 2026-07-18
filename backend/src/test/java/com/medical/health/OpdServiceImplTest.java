package com.medical.health;

import com.medical.health.dto.OpdEncounterRequest;
import com.medical.health.dto.OpdEncounterResponse;
import com.medical.health.entity.Appointment;
import com.medical.health.entity.OpdEncounter;
import com.medical.health.repository.AppointmentRepository;
import com.medical.health.repository.OpdEncounterRepository;
import com.medical.health.service.impl.OpdServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpdServiceImplTest {

    @Mock
    private OpdEncounterRepository opdEncounterRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private OpdServiceImpl opdService;

    @Test
    void createEncounterShouldReturnResponse() {
        OpdEncounterRequest request = new OpdEncounterRequest(
                UUID.randomUUID(),
                "Consultation completed",
                "Paracetamol 500mg",
                1500.0
        );

        Appointment appointment = new Appointment();
        appointment.setId(UUID.randomUUID());

        when(appointmentRepository.findById(any())).thenReturn(Optional.of(appointment));
        when(opdEncounterRepository.save(any(OpdEncounter.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OpdEncounterResponse response = opdService.createEncounter(request);

        assertNotNull(response);
        assertEquals("Consultation completed", response.notes());
    }
}
