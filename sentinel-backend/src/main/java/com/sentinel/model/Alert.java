package com.sentinel.model;

import java.time.Instant;

/**
 * Record representing a triggered alert.
 */
public record Alert(
    String alertId,
    String repoName,
    String ruleName,
    AlertSeverity severity,
    String message,
    Instant triggeredAt,
    String status
) {}
