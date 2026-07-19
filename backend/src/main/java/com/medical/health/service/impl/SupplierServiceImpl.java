package com.medical.health.service.impl;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.SupplierRequest;
import com.medical.health.dto.SupplierResponse;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.Supplier;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.mapper.SupplierMapper;
import com.medical.health.repository.HospitalRepository;
import com.medical.health.repository.SupplierRepository;
import com.medical.health.service.SupplierService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepository supplierRepository;
    private final HospitalRepository hospitalRepository;
    private final SupplierMapper supplierMapper;

    public SupplierServiceImpl(SupplierRepository supplierRepository,
                               HospitalRepository hospitalRepository,
                               SupplierMapper supplierMapper) {
        this.supplierRepository = supplierRepository;
        this.hospitalRepository = hospitalRepository;
        this.supplierMapper = supplierMapper;
    }

    @Override
    public SupplierResponse create(SupplierRequest request) {
        Hospital hospital = hospitalRepository.findById(request.hospitalId())
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));

        if (supplierRepository.existsByHospitalIdAndCodeIgnoreCase(request.hospitalId(), request.code())) {
            throw new BadRequestException("Supplier code already exists for this hospital");
        }

        Supplier supplier = new Supplier();
        supplier.setHospital(hospital);
        supplier.setCode(request.code());
        applyRequest(supplier, request);

        return supplierMapper.toResponse(supplierRepository.save(supplier));
    }

    @Override
    public SupplierResponse update(UUID id, SupplierRequest request) {
        Supplier supplier = findOrThrow(id);

        // Only re-check uniqueness when the code actually changes, otherwise the record collides with itself.
        if (!supplier.getCode().equalsIgnoreCase(request.code())
                && supplierRepository.existsByHospitalIdAndCodeIgnoreCase(supplier.getHospital().getId(), request.code())) {
            throw new BadRequestException("Supplier code already exists for this hospital");
        }
        supplier.setCode(request.code());
        applyRequest(supplier, request);
        supplier.setUpdatedAt(Instant.now());

        return supplierMapper.toResponse(supplierRepository.save(supplier));
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierResponse get(UUID id) {
        return supplierMapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<SupplierResponse> search(UUID hospitalId, String search, Boolean active, Pageable pageable) {
        return PageResponse.from(
                supplierRepository.search(hospitalId, search, active, pageable),
                supplierMapper::toResponse);
    }

    @Override
    public void deactivate(UUID id) {
        Supplier supplier = findOrThrow(id);
        supplier.setActive(false);
        supplier.setUpdatedAt(Instant.now());
        supplierRepository.save(supplier);
    }

    private void applyRequest(Supplier supplier, SupplierRequest request) {
        supplier.setName(request.name());
        supplier.setContactPerson(request.contactPerson());
        supplier.setPhone(request.phone());
        supplier.setEmail(request.email());
        supplier.setAddress(request.address());
        supplier.setGstNumber(request.gstNumber());
    }

    private Supplier findOrThrow(UUID id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));
    }
}
