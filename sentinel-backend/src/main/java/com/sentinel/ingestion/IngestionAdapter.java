package com.sentinel.ingestion;

import com.sentinel.model.Event;

/**
 * IngestionAdapter interface defining the contract for various event sources.
 * Part of the Strategy/Factory pattern for parsing incoming webhooks.
 */
public interface IngestionAdapter {

    /**
     * Returns the type of source this adapter handles (e.g., "github", "ci", "custom").
     */
    String getSourceType();

    /**
     * Validates the payload using the provided signature.
     * Throws an exception if validation fails.
     */
    void validatePayload(String payload, String signature);

    /**
     * Parses the raw payload into a unified Event object.
     */
    Event parse(String payload);
}
