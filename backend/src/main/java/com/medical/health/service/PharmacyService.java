package com.medical.health.service;

import com.medical.health.dto.MedicineRequest;
import com.medical.health.dto.MedicineResponse;

import java.util.List;
import java.util.UUID;

public interface PharmacyService {
    MedicineResponse createMedicine(MedicineRequest request);
    List<MedicineResponse> getAllMedicines();
    MedicineResponse getMedicine(UUID id);
    MedicineResponse updateMedicine(UUID id, MedicineRequest request);
    void deleteMedicine(UUID id);
}
