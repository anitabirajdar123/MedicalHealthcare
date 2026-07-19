package com.medical.health.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record SupplierRequest(
        @NotNull UUID hospitalId,
        @NotBlank @Size(max = 100) String code,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 255) String contactPerson,
        @Size(max = 50) String phone,
        @Email @Size(max = 255) String email,
        @Size(max = 500) String address,
        @Size(max = 50) String gstNumber
) {
}
