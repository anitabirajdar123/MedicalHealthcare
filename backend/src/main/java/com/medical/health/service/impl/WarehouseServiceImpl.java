package com.medical.health.service.impl;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.WarehouseRequest;
import com.medical.health.dto.WarehouseResponse;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.Warehouse;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.mapper.WarehouseMapper;
import com.medical.health.repository.HospitalRepository;
import com.medical.health.repository.WarehouseRepository;
import com.medical.health.service.WarehouseService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class WarehouseServiceImpl implements WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final HospitalRepository hospitalRepository;
    private final WarehouseMapper warehouseMapper;

    public WarehouseServiceImpl(WarehouseRepository warehouseRepository,
                                HospitalRepository hospitalRepository,
                                WarehouseMapper warehouseMapper) {
        this.warehouseRepository = warehouseRepository;
        this.hospitalRepository = hospitalRepository;
        this.warehouseMapper = warehouseMapper;
    }

    @Override
    public WarehouseResponse create(WarehouseRequest request) {
        Hospital hospital = hospitalRepository.findById(request.hospitalId())
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));

        if (warehouseRepository.existsByHospitalIdAndCodeIgnoreCase(request.hospitalId(), request.code())) {
            throw new BadRequestException("Warehouse code already exists for this hospital");
        }

        Warehouse warehouse = new Warehouse();
        warehouse.setHospital(hospital);
        warehouse.setCode(request.code());
        warehouse.setName(request.name());
        warehouse.setLocation(request.location());

        return warehouseMapper.toResponse(warehouseRepository.save(warehouse));
    }

    @Override
    public WarehouseResponse update(UUID id, WarehouseRequest request) {
        Warehouse warehouse = findOrThrow(id);

        if (!warehouse.getCode().equalsIgnoreCase(request.code())
                && warehouseRepository.existsByHospitalIdAndCodeIgnoreCase(warehouse.getHospital().getId(), request.code())) {
            throw new BadRequestException("Warehouse code already exists for this hospital");
        }
        warehouse.setCode(request.code());
        warehouse.setName(request.name());
        warehouse.setLocation(request.location());
        warehouse.setUpdatedAt(Instant.now());

        return warehouseMapper.toResponse(warehouseRepository.save(warehouse));
    }

    @Override
    @Transactional(readOnly = true)
    public WarehouseResponse get(UUID id) {
        return warehouseMapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WarehouseResponse> search(UUID hospitalId, String search, Boolean active, Pageable pageable) {
        return PageResponse.from(
                warehouseRepository.search(hospitalId, search, active, pageable),
                warehouseMapper::toResponse);
    }

    @Override
    public void deactivate(UUID id) {
        Warehouse warehouse = findOrThrow(id);
        warehouse.setActive(false);
        warehouse.setUpdatedAt(Instant.now());
        warehouseRepository.save(warehouse);
    }

    private Warehouse findOrThrow(UUID id) {
        return warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found"));
    }
}
