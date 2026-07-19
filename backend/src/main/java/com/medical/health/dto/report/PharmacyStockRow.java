package com.medical.health.dto.report;

/** Current pharmacy stock holding for one medicine. */
public record PharmacyStockRow(String name, String dosage, Integer stockQuantity, Double price) {
}
