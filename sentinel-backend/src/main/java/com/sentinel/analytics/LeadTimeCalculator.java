package com.sentinel.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;
import com.sentinel.model.TimeWindow;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;

/**
 * Calculates median Lead Time for Changes.
 * Time from first commit to deployment.
 * Implements the Strategy pattern for MetricCalculator.
 */
public class LeadTimeCalculator implements MetricCalculator {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public MetricResult calculate(List<Event> events, String repoName, TimeWindow window) {
        Instant end = Instant.now();
        Instant start = window.getStartTime(end);

        List<Duration> leadTimes = new ArrayList<>();

        for (Event deployEvent : events) {
            if ("deployment".equals(deployEvent.eventType())) {
                try {
                    JsonNode payload = objectMapper.readTree(deployEvent.rawPayload());
                    // Simplified logic: finding a matching push event (or extracting timestamp from payload)
                    // In reality we would trace commits to deployment. Here we find first commit timestamp from payload if available.
                    // For the sake of the exercise, we will assume deployment payload contains 'first_commit_timestamp'.
                    if (payload.has("first_commit_timestamp")) {
                        Instant commitTime = Instant.parse(payload.get("first_commit_timestamp").asText());
                        leadTimes.add(Duration.between(commitTime, deployEvent.timestamp()));
                    }
                } catch (Exception e) {
                    System.err.println("Error parsing deployment event: " + e.getMessage());
                }
            }
        }

        double medianHours = 0;
        if (!leadTimes.isEmpty()) {
            Collections.sort(leadTimes);
            Duration medianDuration = leadTimes.get(leadTimes.size() / 2);
            if (leadTimes.size() % 2 == 0) {
                Duration mid2 = leadTimes.get(leadTimes.size() / 2 - 1);
                medianDuration = medianDuration.plus(mid2).dividedBy(2);
            }
            medianHours = medianDuration.toMinutes() / 60.0;
        }

        return new MetricResult(
            "Lead Time for Changes",
            medianHours,
            "hours",
            repoName,
            Instant.now(),
            start,
            end,
            null
        );
    }
}
