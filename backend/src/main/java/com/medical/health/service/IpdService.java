package com.medical.health.service;

import com.medical.health.dto.IpdAdmissionRequest;
import com.medical.health.dto.IpdAdmissionResponse;

public interface IpdService {
    IpdAdmissionResponse createAdmission(IpdAdmissionRequest request);
}
