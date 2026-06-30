package com.sentinel.model;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public enum TimeWindow {
    LAST_24H(1, ChronoUnit.DAYS),
    LAST_7D(7, ChronoUnit.DAYS),
    LAST_30D(30, ChronoUnit.DAYS);

    private final long amount;
    private final ChronoUnit unit;

    TimeWindow(long amount, ChronoUnit unit) {
        this.amount = amount;
        this.unit = unit;
    }

    public Instant getStartTime(Instant endTime) {
        return endTime.minus(amount, unit);
    }
}
