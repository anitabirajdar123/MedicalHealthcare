package com.medical.health.dto.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One day's aggregated value, used for trend charts. */
public record DailyValueRow(LocalDate day, BigDecimal value) {

    /**
     * Accepts a count-style aggregate.
     *
     * <p>{@code COUNT} yields a {@code Long}, so a trend built from counts cannot bind to the
     * canonical constructor. Converting here keeps the query free of a cast whose result type
     * varies by dialect.</p>
     */
    public DailyValueRow(LocalDate day, Long value) {
        this(day, BigDecimal.valueOf(value == null ? 0L : value));
    }
}
