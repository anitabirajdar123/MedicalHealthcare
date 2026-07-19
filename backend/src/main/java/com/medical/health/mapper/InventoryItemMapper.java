package com.medical.health.mapper;

import com.medical.health.dto.InventoryItemResponse;
import com.medical.health.entity.InventoryItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface InventoryItemMapper {

    @Mapping(target = "hospitalId", source = "hospital.id")
    @Mapping(target = "preferredSupplierId", source = "preferredSupplier.id")
    @Mapping(target = "preferredSupplierName", source = "preferredSupplier.name")
    InventoryItemResponse toResponse(InventoryItem item);
}
