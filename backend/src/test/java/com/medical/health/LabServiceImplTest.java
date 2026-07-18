package com.medical.health;

import com.medical.health.dto.LabOrderRequest;
import com.medical.health.dto.LabOrderResponse;
import com.medical.health.entity.LabOrder;
import com.medical.health.entity.Patient;
import com.medical.health.repository.LabOrderRepository;
import com.medical.health.repository.PatientRepository;
import com.medical.health.service.impl.LabServiceImpl;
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
class LabServiceImplTest {

    @Mock
    private LabOrderRepository labOrderRepository;

    @Mock
    private PatientRepository patientRepository;

    @InjectMocks
    private LabServiceImpl labService;

    @Test
    void createOrderShouldReturnResponse() {
        LabOrderRequest request = new LabOrderRequest(UUID.randomUUID(), "CBC", "PENDING");
        Patient patient = new Patient();
        patient.setId(UUID.randomUUID());

        when(patientRepository.findById(any())).thenReturn(Optional.of(patient));
        when(labOrderRepository.save(any(LabOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LabOrderResponse response = labService.createOrder(request);

        assertNotNull(response);
        assertEquals("CBC", response.testName());
    }
}
