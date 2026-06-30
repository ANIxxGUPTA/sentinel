package com.sentinel.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;
import com.sentinel.model.TimeWindow;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Calculates Churn Score.
 * Top-5 high-churn files.
 * Implements the Strategy pattern for MetricCalculator.
 */
public class ChurnScoreCalculator implements MetricCalculator {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public MetricResult calculate(List<Event> events, String repoName, TimeWindow window) {
        Instant end = Instant.now();
        Instant start = window.getStartTime(end);

        Map<String, Set<String>> fileToCommitsMap = new HashMap<>();
        int totalCommits = 0;

        for (Event event : events) {
            if ("push".equals(event.eventType())) {
                try {
                    JsonNode payload = objectMapper.readTree(event.rawPayload());
                    if (payload.has("commits")) {
                        for (JsonNode commit : payload.get("commits")) {
                            totalCommits++;
                            String commitId = commit.path("id").asText();
                            
                            // Iterate modified/added files
                            List<String> files = new ArrayList<>();
                            if (commit.has("modified")) {
                                commit.get("modified").forEach(node -> files.add(node.asText()));
                            }
                            if (commit.has("added")) {
                                commit.get("added").forEach(node -> files.add(node.asText()));
                            }

                            for (String file : files) {
                                fileToCommitsMap.computeIfAbsent(file, k -> new HashSet<>()).add(commitId);
                            }
                        }
                    }
                } catch (Exception e) {
                    System.err.println("Error parsing push event for churn: " + e.getMessage());
                }
            }
        }

        final int commitsCount = totalCommits;
        
        // Find high churn files (>25% commits) and take top 5
        List<Map.Entry<String, Set<String>>> topFiles = fileToCommitsMap.entrySet().stream()
                .filter(entry -> commitsCount > 0 && ((double) entry.getValue().size() / commitsCount) > 0.25)
                .sorted((e1, e2) -> Integer.compare(e2.getValue().size(), e1.getValue().size()))
                .limit(5)
                .collect(Collectors.toList());

        ArrayNode jsonArray = objectMapper.createArrayNode();
        double highestChurn = 0;
        for (Map.Entry<String, Set<String>> entry : topFiles) {
            ObjectNode node = objectMapper.createObjectNode();
            node.put("file", entry.getKey());
            node.put("touchCount", entry.getValue().size());
            jsonArray.add(node);
            highestChurn = Math.max(highestChurn, entry.getValue().size());
        }

        return new MetricResult(
                "Churn Score",
                highestChurn,
                "commits",
                repoName,
                Instant.now(),
                start,
                end,
                jsonArray.toString()
        );
    }
}
