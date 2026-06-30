package com.sentinel.ingestion;

import com.sentinel.model.Event;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;

/**
 * Adapter for handling Custom SDK events.
 */
public class CustomSDKAdapter implements IngestionAdapter {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String getSourceType() {
        return "custom";
    }

    @Override
    public void validatePayload(String payload, String signature) {
        // Custom SDK validation logic goes here.
    }

    @Override
    public Event parse(String payload) {
        try {
            JsonNode node = objectMapper.readTree(payload);
            return new Event(
                UUID.randomUUID().toString(),
                getSourceType(),
                node.path("event_type").asText("custom_event"),
                node.path("repository").asText("unknown"),
                node.path("author").asText(null),
                Instant.now(),
                payload
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse Custom SDK payload", e);
        }
    }
}
