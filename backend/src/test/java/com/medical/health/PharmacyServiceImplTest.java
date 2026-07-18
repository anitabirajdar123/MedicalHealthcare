package com.medical.health;

import com.medical.health.dto.MedicineRequest;
import com.medical.health.dto.MedicineResponse;
import com.medical.health.entity.Medicine;
import com.medical.health.repository.MedicineRepository;
import com.medical.health.service.impl.PharmacyServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PharmacyServiceImplTest {

    @Mock
    private MedicineRepository medicineRepository;

    @InjectMocks
    private PharmacyServiceImpl pharmacyService;

    @Test
    void createMedicineShouldReturnResponse() {
        MedicineRequest request = new MedicineRequest("Paracetamol", "500mg", 100, 10.5);
        when(medicineRepository.save(any(Medicine.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MedicineResponse response = pharmacyService.createMedicine(request);

        assertNotNull(response);
        assertEquals("Paracetamol", response.name());
    }
}
