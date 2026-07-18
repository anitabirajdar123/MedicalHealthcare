package com.medical.health.service.impl;

import com.medical.health.dto.IpdAdmissionRequest;
import com.medical.health.dto.IpdAdmissionResponse;
import com.medical.health.entity.IpdAdmission;
import com.medical.health.entity.Patient;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.repository.IpdAdmissionRepository;
import com.medical.health.repository.PatientRepository;
import com.medical.health.service.IpdService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IpdServiceImpl implements IpdService {

    private final IpdAdmissionRepository admissionRepository;
    private final PatientRepository patientRepository;

    public IpdServiceImpl(IpdAdmissionRepository admissionRepository, PatientRepository patientRepository) {
        this.admissionRepository = admissionRepository;
        this.patientRepository = patientRepository;
    }

    @Override
    @Transactional
    public IpdAdmissionResponse createAdmission(IpdAdmissionRequest request) {
        Patient patient = patientRepository.findById(request.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        IpdAdmission admission = new IpdAdmission();
        admission.setPatient(patient);
        admission.setWard(request.ward());
        admission.setBedNumber(request.bedNumber());
        admission.setAdmissionDate(request.admissionDate());
        admission.setStatus(request.status());

        IpdAdmission saved = admissionRepository.save(admission);
        return new IpdAdmissionResponse(
                saved.getId(),
                saved.getPatient().getId(),
                saved.getWard(),
                saved.getBedNumber(),
                saved.getAdmissionDate(),
                saved.getStatus(),
                saved.getCreatedAt(),
                saved.getUpdatedAt()
        );
    }
}
