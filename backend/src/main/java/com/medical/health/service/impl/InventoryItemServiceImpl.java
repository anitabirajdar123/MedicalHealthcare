package com.medical.health.service.impl;

import com.medical.health.common.PageResponse;
import com.medical.health.dto.InventoryItemRequest;
import com.medical.health.dto.InventoryItemResponse;
import com.medical.health.entity.Hospital;
import com.medical.health.entity.InventoryItem;
import com.medical.health.entity.ItemCategory;
import com.medical.health.entity.Supplier;
import com.medical.health.exception.BadRequestException;
import com.medical.health.exception.ResourceNotFoundException;
import com.medical.health.mapper.InventoryItemMapper;
import com.medical.health.repository.HospitalRepository;
import com.medical.health.repository.InventoryItemRepository;
import com.medical.health.repository.SupplierRepository;
import com.medical.health.service.InventoryItemService;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@Transactional
public class InventoryItemServiceImpl implements InventoryItemService {

    private final InventoryItemRepository itemRepository;
    private final HospitalRepository hospitalRepository;
    private final SupplierRepository supplierRepository;
    private final InventoryItemMapper itemMapper;

    public InventoryItemServiceImpl(InventoryItemRepository itemRepository,
                                    HospitalRepository hospitalRepository,
                                    SupplierRepository supplierRepository,
                                    InventoryItemMapper itemMapper) {
        this.itemRepository = itemRepository;
        this.hospitalRepository = hospitalRepository;
        this.supplierRepository = supplierRepository;
        this.itemMapper = itemMapper;
    }

    @Override
    public InventoryItemResponse create(InventoryItemRequest request) {
        Hospital hospital = hospitalRepository.findById(request.hospitalId())
                .orElseThrow(() -> new ResourceNotFoundException("Hospital not found"));

        if (itemRepository.existsByHospitalIdAndItemCodeIgnoreCase(request.hospitalId(), request.itemCode())) {
            throw new BadRequestException("Item code already exists for this hospital");
        }

        InventoryItem item = new InventoryItem();
        item.setHospital(hospital);
        item.setItemCode(request.itemCode());
        applyRequest(item, request);

        return itemMapper.toResponse(itemRepository.save(item));
    }

    @Override
    public InventoryItemResponse update(UUID id, InventoryItemRequest request) {
        InventoryItem item = findOrThrow(id);

        if (!item.getItemCode().equalsIgnoreCase(request.itemCode())
                && itemRepository.existsByHospitalIdAndItemCodeIgnoreCase(item.getHospital().getId(), request.itemCode())) {
            throw new BadRequestException("Item code already exists for this hospital");
        }
        item.setItemCode(request.itemCode());
        applyRequest(item, request);
        item.setUpdatedAt(Instant.now());

        return itemMapper.toResponse(itemRepository.save(item));
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryItemResponse get(UUID id) {
        return itemMapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InventoryItemResponse> search(UUID hospitalId, String search, ItemCategory category,
                                                      Boolean active, Pageable pageable) {
        return PageResponse.from(
                itemRepository.search(hospitalId, search, category, active, pageable),
                itemMapper::toResponse);
    }

    @Override
    public void deactivate(UUID id) {
        InventoryItem item = findOrThrow(id);
        item.setActive(false);
        item.setUpdatedAt(Instant.now());
        itemRepository.save(item);
    }

    private void applyRequest(InventoryItem item, InventoryItemRequest request) {
        item.setName(request.name());
        item.setDescription(request.description());
        item.setCategory(request.category());
        item.setUnitOfMeasure(request.unitOfMeasure());
        item.setReorderLevel(request.reorderLevel());
        item.setUnitCost(request.unitCost());
        item.setBatchTracked(request.batchTracked());
        item.setPreferredSupplier(resolveSupplier(request));
    }

    /**
     * Resolves the optional preferred supplier, enforcing that it belongs to the item's hospital.
     */
    private Supplier resolveSupplier(InventoryItemRequest request) {
        if (request.preferredSupplierId() == null) {
            return null;
        }
        Supplier supplier = supplierRepository.findById(request.preferredSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));
        if (!supplier.getHospital().getId().equals(request.hospitalId())) {
            throw new BadRequestException("Supplier does not belong to the specified hospital");
        }
        return supplier;
    }

    private InventoryItem findOrThrow(UUID id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory item not found"));
    }
}
