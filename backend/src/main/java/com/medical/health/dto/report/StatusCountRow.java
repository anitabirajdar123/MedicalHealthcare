package com.medical.health.dto.report;

/** A simple status/count pair, used where a report only needs a status breakdown. */
public record StatusCountRow(String status, long count) {
}
