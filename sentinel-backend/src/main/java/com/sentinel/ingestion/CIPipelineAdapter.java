package com.sentinel.ingestion;

import com.sentinel.model.Event;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;

/**
 * Adapter for handling CI Pipeline events.
 */
public class CIPipelineAdapter implements IngestionAdapter {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public String getSourceType() {
        return "ci";
    }

    @Override
    public void validatePayload(String payload, String signature) {
        // CI validation logic (e.g., matching a shared token) goes here.
    }

    @Override
    public Event parse(String payload) {
        try {
            JsonNode node = objectMapper.readTree(payload);
            String repoName = node.path("repository").asText("unknown");
            String status = node.path("build_status").asText("unknown");
            
            return new Event(
                UUID.randomUUID().toString(),
                getSourceType(),
                "ci_build_" + status,
                repoName,
                null,
                Instant.now(),
                payload
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse CI payload", e);
        }
    }
}
