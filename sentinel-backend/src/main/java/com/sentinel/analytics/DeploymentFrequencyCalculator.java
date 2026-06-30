package com.sentinel.analytics;

import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;
import com.sentinel.model.TimeWindow;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Calculates Deployment Frequency.
 * Deploys per day.
 * Implements the Strategy pattern for MetricCalculator.
 */
public class DeploymentFrequencyCalculator implements MetricCalculator {

    @Override
    public MetricResult calculate(List<Event> events, String repoName, TimeWindow window) {
        Instant end = Instant.now();
        Instant start = window.getStartTime(end);

        long deploymentCount = events.stream()
                .filter(e -> "deployment".equals(e.eventType()))
                .count();

        long days = ChronoUnit.DAYS.between(start, end);
        if (days == 0) days = 1; // prevent division by zero for small windows

        double frequency = (double) deploymentCount / days;

        return new MetricResult(
                "Deployment Frequency",
                frequency,
                "deploys/day",
                repoName,
                Instant.now(),
                start,
                end,
                null
        );
    }
}
