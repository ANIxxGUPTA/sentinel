package com.sentinel.model;

public record DoraMetrics(
    double deploymentFrequency,
    double leadTime,
    double changeFailureRate,
    double mttr
) {}
