package com.medical.health.dto;

import java.util.UUID;

public record MedicineResponse(UUID id, String name, String dosage, Integer stockQuantity, Double price) {
}
