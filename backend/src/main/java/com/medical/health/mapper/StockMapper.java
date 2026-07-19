package com.medical.health.mapper;

import com.medical.health.dto.StockMovementResponse;
import com.medical.health.dto.StockTransferResponse;
import com.medical.health.entity.StockLedgerEntry;
import com.medical.health.entity.StockTransfer;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface StockMapper {

    @Mapping(target = "itemId", source = "item.id")
    @Mapping(target = "itemName", source = "item.name")
    @Mapping(target = "warehouseId", source = "warehouse.id")
    @Mapping(target = "warehouseName", source = "warehouse.name")
    StockMovementResponse toMovementResponse(StockLedgerEntry entry);

    @Mapping(target = "itemId", source = "item.id")
    @Mapping(target = "itemName", source = "item.name")
    @Mapping(target = "sourceWarehouseId", source = "sourceWarehouse.id")
    @Mapping(target = "sourceWarehouseName", source = "sourceWarehouse.name")
    @Mapping(target = "destinationWarehouseId", source = "destinationWarehouse.id")
    @Mapping(target = "destinationWarehouseName", source = "destinationWarehouse.name")
    StockTransferResponse toTransferResponse(StockTransfer transfer);
}
