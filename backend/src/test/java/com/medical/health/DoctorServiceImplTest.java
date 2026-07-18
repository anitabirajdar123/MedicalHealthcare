package com.medical.health;

import com.medical.health.dto.DoctorRequest;
import com.medical.health.dto.DoctorResponse;
import com.medical.health.entity.Department;
import com.medical.health.entity.Doctor;
import com.medical.health.repository.DepartmentRepository;
import com.medical.health.repository.DoctorRepository;
import com.medical.health.service.impl.DoctorServiceImpl;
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
class DoctorServiceImplTest {

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @InjectMocks
    private DoctorServiceImpl doctorService;

    @Test
    void createDoctorShouldReturnResponse() {
        DoctorRequest request = new DoctorRequest(
                "DOC-1001",
                "Dr. Jane",
                "Smith",
                "MBBS, MD",
                "Cardiology",
                12,
                2500.0,
                true,
                UUID.randomUUID()
        );

        Department department = new Department();
        department.setId(UUID.randomUUID());
        department.setName("Cardiology");

        when(departmentRepository.findById(any())).thenReturn(Optional.of(department));
        when(doctorRepository.save(any(Doctor.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DoctorResponse response = doctorService.createDoctor(request);

        assertNotNull(response);
        assertEquals("Dr. Jane", response.firstName());
    }
}
