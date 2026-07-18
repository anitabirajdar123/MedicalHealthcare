package com.medical.health;

import com.medical.health.dto.IpdAdmissionRequest;
import com.medical.health.dto.IpdAdmissionResponse;
import com.medical.health.entity.IpdAdmission;
import com.medical.health.entity.Patient;
import com.medical.health.repository.IpdAdmissionRepository;
import com.medical.health.repository.PatientRepository;
import com.medical.health.service.impl.IpdServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IpdServiceImplTest {

    @Mock
    private IpdAdmissionRepository admissionRepository;

    @Mock
    private PatientRepository patientRepository;

    @InjectMocks
    private IpdServiceImpl ipdService;

    @Test
    void createAdmissionShouldReturnResponse() {
        IpdAdmissionRequest request = new IpdAdmissionRequest(
                UUID.randomUUID(),
                "Ward A",
                "Bed 12",
                LocalDate.now(),
                "ADMITTED"
        );

        Patient patient = new Patient();
        patient.setId(UUID.randomUUID());

        when(patientRepository.findById(any())).thenReturn(Optional.of(patient));
        when(admissionRepository.save(any(IpdAdmission.class))).thenAnswer(invocation -> invocation.getArgument(0));

        IpdAdmissionResponse response = ipdService.createAdmission(request);

        assertNotNull(response);
        assertEquals("ADMITTED", response.status());
    }
}
