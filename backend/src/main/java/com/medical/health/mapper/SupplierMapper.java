package com.medical.health.mapper;

import com.medical.health.dto.SupplierResponse;
import com.medical.health.entity.Supplier;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface SupplierMapper {

    @Mapping(target = "hospitalId", source = "hospital.id")
    SupplierResponse toResponse(Supplier supplier);
}
