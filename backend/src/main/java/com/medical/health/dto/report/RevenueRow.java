package com.medical.health.dto.report;

import java.math.BigDecimal;

/** Revenue aggregated for one billing status. */
public record RevenueRow(String status, long invoiceCount, BigDecimal totalAmount) {
}
