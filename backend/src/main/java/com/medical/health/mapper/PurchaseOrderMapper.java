package com.medical.health.mapper;

import com.medical.health.dto.PurchaseOrderLineResponse;
import com.medical.health.dto.PurchaseOrderResponse;
import com.medical.health.entity.PurchaseOrder;
import com.medical.health.entity.PurchaseOrderLine;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PurchaseOrderMapper {

    @Mapping(target = "hospitalId", source = "hospital.id")
    @Mapping(target = "supplierId", source = "supplier.id")
    @Mapping(target = "supplierName", source = "supplier.name")
    @Mapping(target = "warehouseId", source = "warehouse.id")
    @Mapping(target = "warehouseName", source = "warehouse.name")
    PurchaseOrderResponse toResponse(PurchaseOrder purchaseOrder);

    @Mapping(target = "itemId", source = "item.id")
    @Mapping(target = "itemCode", source = "item.itemCode")
    @Mapping(target = "itemName", source = "item.name")
    PurchaseOrderLineResponse toLineResponse(PurchaseOrderLine line);
}
