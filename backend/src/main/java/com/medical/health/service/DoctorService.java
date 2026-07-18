package com.medical.health.service;

import com.medical.health.dto.DoctorRequest;
import com.medical.health.dto.DoctorResponse;

public interface DoctorService {
    DoctorResponse createDoctor(DoctorRequest request);
}
