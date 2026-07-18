package com.medical.health.service.impl;

import com.medical.health.dto.LabOrderRequest;
import com.medical.health.dto.LabOrderResponse;
import com.medical.health.entity.LabOrder;
import com.medical.health.entity.Patient;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.repository.LabOrderRepository;
import com.medical.health.repository.PatientRepository;
import com.medical.health.service.LabService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LabServiceImpl implements LabService {

    private final LabOrderRepository labOrderRepository;
    private final PatientRepository patientRepository;

    public LabServiceImpl(LabOrderRepository labOrderRepository, PatientRepository patientRepository) {
        this.labOrderRepository = labOrderRepository;
        this.patientRepository = patientRepository;
    }

    @Override
    @Transactional
    public LabOrderResponse createOrder(LabOrderRequest request) {
        Patient patient = patientRepository.findById(request.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        LabOrder order = new LabOrder();
        order.setPatient(patient);
        order.setTestName(request.testName());
        order.setStatus(request.status() == null ? "PENDING" : request.status());

        LabOrder saved = labOrderRepository.save(order);
        return new LabOrderResponse(
                saved.getId(),
                saved.getPatient().getId(),
                saved.getTestName(),
                saved.getStatus(),
                saved.getResult(),
                saved.getCreatedAt(),
                saved.getUpdatedAt()
        );
    }
}
