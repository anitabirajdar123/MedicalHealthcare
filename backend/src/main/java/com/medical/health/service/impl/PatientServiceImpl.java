package com.medical.health.service.impl;

import com.medical.health.dto.PatientRequest;
import com.medical.health.dto.PatientResponse;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.Patient;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.repository.HospitalRepository;
import com.medical.health.repository.PatientRepository;
import com.medical.health.service.PatientService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
public class PatientServiceImpl implements PatientService {

    private final PatientRepository patientRepository;
    private final HospitalRepository hospitalRepository;

    public PatientServiceImpl(PatientRepository patientRepository, HospitalRepository hospitalRepository) {
        this.patientRepository = patientRepository;
        this.hospitalRepository = hospitalRepository;
    }

    @Override
    @Transactional
    public PatientResponse createPatient(PatientRequest request) {
        if (patientRepository.findByPatientNumber(request.patientNumber()).isPresent()) {
            throw new BadRequestException("Patient number already exists");
        }

        Hospital hospital = hospitalRepository.findById(request.hospitalId())
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));

        Patient patient = new Patient();
        patient.setPatientNumber(request.patientNumber());
        patient.setFirstName(request.firstName());
        patient.setLastName(request.lastName());
        patient.setDateOfBirth(request.dateOfBirth() == null ? null : LocalDate.parse(request.dateOfBirth()));
        patient.setGender(request.gender());
        patient.setBloodGroup(request.bloodGroup());
        patient.setPhone(request.phone());
        patient.setEmail(request.email());
        patient.setAddress(request.address());
        patient.setEmergencyContactName(request.emergencyContactName());
        patient.setEmergencyContactPhone(request.emergencyContactPhone());
        patient.setInsuranceNumber(request.insuranceNumber());
        patient.setAllergies(request.allergies());
        patient.setMedicalHistory(request.medicalHistory());
        patient.setActive(request.active());
        patient.setHospital(hospital);

        Patient saved = patientRepository.save(patient);
        return new PatientResponse(
                saved.getId(),
                saved.getPatientNumber(),
                saved.getFirstName(),
                saved.getLastName(),
                saved.getDateOfBirth() == null ? null : saved.getDateOfBirth().toString(),
                saved.getGender(),
                saved.getBloodGroup(),
                saved.getPhone(),
                saved.getEmail(),
                saved.getAddress(),
                saved.getEmergencyContactName(),
                saved.getEmergencyContactPhone(),
                saved.getInsuranceNumber(),
                saved.getAllergies(),
                saved.getMedicalHistory(),
                saved.isActive(),
                saved.getHospital().getId(),
                saved.getCreatedAt(),
                saved.getUpdatedAt()
        );
    }
}
