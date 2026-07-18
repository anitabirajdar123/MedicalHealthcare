package com.medical.health;

import com.medical.health.dto.PatientRequest;
import com.medical.health.dto.PatientResponse;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.Patient;
import com.medical.health.repository.HospitalRepository;
import com.medical.health.repository.PatientRepository;
import com.medical.health.service.impl.PatientServiceImpl;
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
class PatientServiceImplTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private HospitalRepository hospitalRepository;

    @InjectMocks
    private PatientServiceImpl patientService;

    @Test
    void createPatientShouldReturnResponse() {
        PatientRequest request = new PatientRequest(
                "P-1001",
                "Jane",
                "Doe",
                "1990-01-01",
                "FEMALE",
                "O+",
                "+1234567890",
                "jane@example.com",
                "123 Main St",
                "John Doe",
                "+1234567891",
                "INS-001",
                "Peanuts",
                "Asthma",
                true,
                UUID.randomUUID()
        );

        Hospital hospital = new Hospital();
        hospital.setId(UUID.randomUUID());
        hospital.setName("Apollo");

        when(hospitalRepository.findById(any())).thenReturn(Optional.of(hospital));
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PatientResponse response = patientService.createPatient(request);

        assertNotNull(response);
        assertEquals("Jane", response.firstName());
    }
}
