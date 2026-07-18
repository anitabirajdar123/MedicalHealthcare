package com.medical.health.service;

import com.medical.health.dto.EmrVisitRequest;
import com.medical.health.dto.EmrVisitResponse;

public interface EmrService {
    EmrVisitResponse createVisit(EmrVisitRequest request);
}
