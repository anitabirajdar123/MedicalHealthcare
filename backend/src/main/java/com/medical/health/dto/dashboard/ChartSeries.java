package com.medical.health.dto.dashboard;

import java.util.List;

/**
 * A named set of points with the chart shape to draw them as.
 *
 * @param key       stable identifier, so the frontend can place a series without matching on title
 * @param title     human-readable heading
 * @param chartType shape to render
 * @param points    plotted values, ordered as they should appear
 */
public record ChartSeries(String key, String title, ChartType chartType, List<ChartPoint> points) {
}
