package com.medical.health.service;

import com.medical.health.dto.OpdEncounterRequest;
import com.medical.health.dto.OpdEncounterResponse;

public interface OpdService {
    OpdEncounterResponse createEncounter(OpdEncounterRequest request);
}
