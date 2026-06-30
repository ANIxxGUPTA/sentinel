package com.sentinel.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;
import com.sentinel.model.TimeWindow;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Calculates Mean Time To Recovery (MTTR).
 * Matches incident_created and incident_resolved events.
 * Implements the Strategy pattern for MetricCalculator.
 */
public class MTTRCalculator implements MetricCalculator {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public MetricResult calculate(List<Event> events, String repoName, TimeWindow window) {
        Instant end = Instant.now();
        Instant start = window.getStartTime(end);

        Map<String, Instant> incidentStartTimes = new HashMap<>();
        double totalRecoveryMinutes = 0;
        int resolvedIncidents = 0;

        for (Event event : events) {
            try {
                JsonNode payload = objectMapper.readTree(event.rawPayload());
                String correlationId = payload.has("correlationId") ? payload.get("correlationId").asText() : null;
                
                if (correlationId != null) {
                    if ("incident_created".equals(event.eventType())) {
                        incidentStartTimes.put(correlationId, event.timestamp());
                    } else if ("incident_resolved".equals(event.eventType())) {
                        Instant startTime = incidentStartTimes.get(correlationId);
                        if (startTime != null) {
                            Duration recoveryTime = Duration.between(startTime, event.timestamp());
                            totalRecoveryMinutes += recoveryTime.toMinutes();
                            resolvedIncidents++;
                            incidentStartTimes.remove(correlationId);
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("Error parsing incident event: " + e.getMessage());
            }
        }

        double meanMttr = resolvedIncidents > 0 ? totalRecoveryMinutes / resolvedIncidents : 0.0;

        return new MetricResult(
                "MTTR",
                meanMttr,
                "minutes",
                repoName,
                Instant.now(),
                start,
                end,
                null
        );
    }
}
