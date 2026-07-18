package com.medical.health.controller;

import com.medical.health.dto.MedicineRequest;
import com.medical.health.dto.MedicineResponse;
import com.medical.health.service.PharmacyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/pharmacy")
public class PharmacyController {

    private final PharmacyService pharmacyService;

    public PharmacyController(PharmacyService pharmacyService) {
        this.pharmacyService = pharmacyService;
    }

    @PostMapping("/medicines")
    @ResponseStatus(HttpStatus.CREATED)
    public MedicineResponse createMedicine(@Valid @RequestBody MedicineRequest request) {
        return pharmacyService.createMedicine(request);
    }

    @GetMapping("/medicines")
    public List<MedicineResponse> getAllMedicines() {
        return pharmacyService.getAllMedicines();
    }

    @GetMapping("/medicines/{id}")
    public MedicineResponse getMedicine(@PathVariable UUID id) {
        return pharmacyService.getMedicine(id);
    }

    @PutMapping("/medicines/{id}")
    public MedicineResponse updateMedicine(@PathVariable UUID id, @Valid @RequestBody MedicineRequest request) {
        return pharmacyService.updateMedicine(id, request);
    }

    @DeleteMapping("/medicines/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMedicine(@PathVariable UUID id) {
        pharmacyService.deleteMedicine(id);
    }
}
