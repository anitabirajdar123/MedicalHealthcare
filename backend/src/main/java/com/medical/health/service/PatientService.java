package com.medical.health.service;

import com.medical.health.dto.PatientRequest;
import com.medical.health.dto.PatientResponse;

public interface PatientService {
    PatientResponse createPatient(PatientRequest request);
}
