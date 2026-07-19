package com.medical.health.dto.dashboard;

/**
 * A single headline figure on a dashboard.
 *
 * @param key   stable identifier for frontend placement
 * @param label display label
 * @param value the figure itself
 * @param type  how to format it
 * @param note  optional caveat shown with the figure, used where the data is known to be partial
 */
public record KpiCard(String key, String label, Number value, MetricType type, String note) {

    public static KpiCard count(String key, String label, Number value) {
        return new KpiCard(key, label, value, MetricType.COUNT, null);
    }

    public static KpiCard currency(String key, String label, Number value) {
        return new KpiCard(key, label, value, MetricType.CURRENCY, null);
    }
}
