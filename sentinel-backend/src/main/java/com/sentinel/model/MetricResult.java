package com.sentinel.model;

import java.time.Instant;

/**
 * Record representing the computed result of a DORA metric or health score.
 */
public record MetricResult(
    String metricName,
    double value,
    String unit,
    String repoName,
    Instant calculatedAt,
    Instant windowStart,
    Instant windowEnd,
    String metadata
) {}
