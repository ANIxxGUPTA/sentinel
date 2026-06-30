package com.sentinel.model;

import java.time.Instant;

/**
 * Represents a unified event from any ingestion source.
 * This class is used throughout the analytics engine and event bus.
 */
public record Event(
    String eventId,
    String sourceType,
    String eventType,
    String repoName,
    String authorEmail,
    Instant timestamp,
    String rawPayload
) {}
