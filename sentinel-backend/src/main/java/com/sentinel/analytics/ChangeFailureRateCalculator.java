package com.sentinel.analytics;

import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;
import com.sentinel.model.TimeWindow;

import java.time.Instant;
import java.util.List;

/**
 * Calculates Change Failure Rate.
 * (deployment_failure_events / total_deployment_events) * 100.
 * Implements the Strategy pattern for MetricCalculator.
 */
public class ChangeFailureRateCalculator implements MetricCalculator {

    @Override
    public MetricResult calculate(List<Event> events, String repoName, TimeWindow window) {
        Instant end = Instant.now();
        Instant start = window.getStartTime(end);

        long totalDeployments = 0;
        long failedDeployments = 0;

        for (Event event : events) {
            if ("deployment".equals(event.eventType())) {
                totalDeployments++;
            } else if ("deployment_failure".equals(event.eventType())) {
                failedDeployments++;
            }
        }

        double rate = totalDeployments > 0 ? ((double) failedDeployments / totalDeployments) * 100.0 : 0.0;

        return new MetricResult(
                "Change Failure Rate",
                rate,
                "percentage",
                repoName,
                Instant.now(),
                start,
                end,
                null
        );
    }
}
