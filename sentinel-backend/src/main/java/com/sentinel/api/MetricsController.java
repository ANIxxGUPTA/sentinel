package com.sentinel.api;

import com.sentinel.api.exceptions.NotFoundException;
import com.sentinel.api.exceptions.UnauthorizedException;
import com.sentinel.api.exceptions.ValidationException;
import com.sentinel.model.DoraMetrics;
import com.sentinel.model.MetricResult;
import com.sentinel.repository.AlertRepository;
import com.sentinel.repository.MetricRepository;
import io.javalin.http.Context;

import java.util.Arrays;
import java.util.List;

public class MetricsController {

    private final MetricRepository metricRepository;
    private final AlertRepository alertRepository;
    private final com.sentinel.cache.MetricsCache metricsCache;

    public MetricsController(MetricRepository metricRepository, AlertRepository alertRepository, com.sentinel.cache.MetricsCache metricsCache) {
        this.metricRepository = metricRepository;
        this.alertRepository = alertRepository;
        this.metricsCache = metricsCache;
    }

    private void requireRepoAccess(Context ctx, String repoName) {
        List<String> repoAccess = ctx.attribute("repoAccess");
        if (repoAccess == null || !repoAccess.contains(repoName)) {
            throw new UnauthorizedException("Access denied for repository: " + repoName);
        }
    }

    public void getMetrics(Context ctx) {
        String repoName = ctx.pathParam("repoName");
        requireRepoAccess(ctx, repoName);
        
        String window = ctx.queryParam("window");
        if (window == null || window.isEmpty()) {
            throw new ValidationException("Missing 'window' query parameter");
        }

        // Technically window should be used to filter or pass, but MetricRepository findLatestByRepo or findByRepoAndMetric
        // In the real system, you'd filter by window. Here we just return all metrics for the repo to simulate.
        List<MetricResult> results = new java.util.ArrayList<>();
        results.addAll(metricRepository.findByRepoAndMetric(repoName, "Lead Time for Changes"));
        results.addAll(metricRepository.findByRepoAndMetric(repoName, "Deployment Frequency"));
        results.addAll(metricRepository.findByRepoAndMetric(repoName, "Change Failure Rate"));
        results.addAll(metricRepository.findByRepoAndMetric(repoName, "MTTR"));
        results.addAll(metricRepository.findByRepoAndMetric(repoName, "Churn Score"));

        ctx.json(results);
    }

    public void getDoraMetrics(Context ctx) {
        String repoName = ctx.pathParam("repoName");
        requireRepoAccess(ctx, repoName);
        String window = ctx.queryParam("window");
        if (window == null) window = "LAST_7D";

        DoraMetrics cached = metricsCache.getDoraMetrics(repoName, window);
        if (cached != null) {
            ctx.json(cached);
            return;
        }

        double leadTime = getLatestMetricValue(repoName, "Lead Time for Changes");
        double deployFreq = getLatestMetricValue(repoName, "Deployment Frequency");
        double cfr = getLatestMetricValue(repoName, "Change Failure Rate");
        double mttr = getLatestMetricValue(repoName, "MTTR");

        DoraMetrics dora = new DoraMetrics(deployFreq, leadTime, cfr, mttr);
        metricsCache.setDoraMetrics(repoName, window, dora);
        ctx.json(dora);
    }

    private double getLatestMetricValue(String repoName, String metricName) {
        List<MetricResult> results = metricRepository.findByRepoAndMetric(repoName, metricName);
        if (results.isEmpty()) return 0.0;
        // Assuming the list is ordered or we just take the last element (latest if appended)
        return results.get(results.size() - 1).value();
    }

    public void getAlerts(Context ctx) {
        String repoName = ctx.pathParam("repoName");
        requireRepoAccess(ctx, repoName);

        ctx.json(alertRepository.findOpenAlertsByRepo(repoName));
    }

    public void acknowledgeAlert(Context ctx) {
        String alertId = ctx.pathParam("alertId");
        // Simplified auth check: could ensure user has access to the repo the alert belongs to
        
        try {
            alertRepository.acknowledge(alertId);
            ctx.status(200).json("{\"status\":\"Acknowledged\"}");
        } catch (Exception e) {
            throw new NotFoundException("Alert not found or failed to acknowledge");
        }
    }

    public void getHealth(Context ctx) {
        long eventsIngested = 0;
        try {
            eventsIngested = (long) com.sentinel.observability.MetricsRegistry.registry.get("sentinel_events_ingested_total").counter().count();
        } catch (Exception ignored) {}

        double avgProcessingLatencyMs = 0;
        try {
            avgProcessingLatencyMs = com.sentinel.observability.MetricsRegistry.registry.get("sentinel_events_processing_duration_seconds").timer().mean(java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (Exception ignored) {}

        String json = String.format("{\"status\":\"UP\",\"eventsIngested\":%d,\"avgProcessingLatencyMs\":%.2f}", 
                eventsIngested, avgProcessingLatencyMs);
        ctx.json(json);
    }

    public void getRepos(Context ctx) {
        // Return mock repos since backend repoAccess claim is stubbed
        ctx.json(Arrays.asList("sentinel-backend", "sentinel-frontend"));
    }
}
