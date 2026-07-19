package com.medical.health.mapper;

import com.medical.health.dto.WarehouseResponse;
import com.medical.health.entity.Warehouse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface WarehouseMapper {

    @Mapping(target = "hospitalId", source = "hospital.id")
    WarehouseResponse toResponse(Warehouse warehouse);
}
