package com.medical.health.dto.dashboard;

/**
 * One plotted value.
 *
 * @param label category or date label for the x-axis
 * @param value the plotted number
 */
public record ChartPoint(String label, Number value) {
}
