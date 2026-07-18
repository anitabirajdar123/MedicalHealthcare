package com.medical.health.service.impl;

import com.medical.health.dto.MedicineRequest;
import com.medical.health.dto.MedicineResponse;
import com.medical.health.entity.Medicine;
import com.medical.health.repository.MedicineRepository;
import com.medical.health.service.PharmacyService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class PharmacyServiceImpl implements PharmacyService {

    private final MedicineRepository medicineRepository;

    public PharmacyServiceImpl(MedicineRepository medicineRepository) {
        this.medicineRepository = medicineRepository;
    }

    @Override
    public MedicineResponse createMedicine(MedicineRequest request) {
        Medicine medicine = new Medicine();
        medicine.setName(request.name());
        medicine.setDosage(request.dosage());
        medicine.setStockQuantity(request.stockQuantity());
        medicine.setPrice(request.price());
        return toResponse(medicineRepository.save(medicine));
    }

    @Override
    public List<MedicineResponse> getAllMedicines() {
        return medicineRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public MedicineResponse getMedicine(UUID id) {
        return toResponse(medicineRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Medicine not found")));
    }

    @Override
    public MedicineResponse updateMedicine(UUID id, MedicineRequest request) {
        Medicine medicine = medicineRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Medicine not found"));
        medicine.setName(request.name());
        medicine.setDosage(request.dosage());
        medicine.setStockQuantity(request.stockQuantity());
        medicine.setPrice(request.price());
        return toResponse(medicineRepository.save(medicine));
    }

    @Override
    public void deleteMedicine(UUID id) {
        medicineRepository.deleteById(id);
    }

    private MedicineResponse toResponse(Medicine medicine) {
        return new MedicineResponse(medicine.getId(), medicine.getName(), medicine.getDosage(), medicine.getStockQuantity(), medicine.getPrice());
    }
}
