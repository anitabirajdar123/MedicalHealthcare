package com.medical.health.dto.report;

/** Laboratory order volume for one test in one status. */
public record LabActivityRow(String testName, String status, long orderCount) {
}
