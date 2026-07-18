package com.medical.health.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record BillingResponse(UUID id, UUID patientId, String insurancePolicyNumber, BigDecimal amount, String status) {
}
