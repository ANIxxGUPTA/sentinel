package com.sentinel.analytics;

/*
 * INTERVIEW NOTE: This class implements the Facade / Observer pattern interface layer. 
 * During an interview, be prepared to explain: 
 * (1) why this pattern was chosen over alternatives (e.g. decouples execution sequence from raw event listeners),
 * (2) what problem it solves here specifically (orchestrates complex DORA metrics calculations uniformly),
 * (3) how it would extend to a new [source/metric/calculator] (simply register a new MetricCalculator into the List).
 */

import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;
import com.sentinel.model.TimeWindow;
import com.sentinel.repository.EventRepository;
import com.sentinel.repository.MetricRepository;

import java.time.Instant;
import java.util.List;
import io.opentelemetry.api.trace.Span;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Analytics Engine that processes events to compute DORA metrics.
 * Implements the Strategy pattern via a list of injected MetricCalculators.
 */
public class AnalyticsEngine {

    private final List<MetricCalculator> calculators;
    private final EventRepository eventRepository;
    private final MetricRepository metricRepository;
    private final ScheduledExecutorService scheduler;

    public AnalyticsEngine(List<MetricCalculator> calculators, 
                           EventRepository eventRepository, 
                           MetricRepository metricRepository) {
        this.calculators = calculators;
        this.eventRepository = eventRepository;
        this.metricRepository = metricRepository;
        this.scheduler = Executors.newScheduledThreadPool(1);
    }

    public void startScheduledTasks(List<String> repoNames) {
        scheduler.scheduleAtFixedRate(() -> {
            for (String repo : repoNames) {
                // Calculate metrics for the last 7 days by default for the scheduled job
                calculateAll(repo, TimeWindow.LAST_7D);
            }
        }, 15, 15, TimeUnit.MINUTES);
    }

    public List<MetricResult> calculateAll(String repoName, TimeWindow window) {
        Instant end = Instant.now();
        Instant start = window.getStartTime(end);

        List<Event> events = eventRepository.findByRepoAndTimeRange(repoName, start, end);
        List<MetricResult> computedMetrics = new java.util.ArrayList<>();
        
        for (MetricCalculator calculator : calculators) {
            Span span = com.sentinel.observability.TracingConfig.getTracer().spanBuilder("metric.calculate")
                    .setAttribute("metric_name", calculator.getClass().getSimpleName())
                    .startSpan();
            long startCalc = System.nanoTime();
            try (io.opentelemetry.context.Scope scope = span.makeCurrent()) {
                MetricResult result = calculator.calculate(events, repoName, window);
                metricRepository.save(result);
                computedMetrics.add(result);
                
                // Invalidate cache (we would ideally inject the cache into AnalyticsEngine or use EventBus)
                // For simplicity, we assume we just rely on TTL for now or send a cache invalidation event.
                // Let's actually just rely on TTL since it's 60 seconds.
            } catch (Exception e) {
                span.recordException(e);
                System.err.println("Error calculating metric with " + calculator.getClass().getSimpleName() + ": " + e.getMessage());
            } finally {
                long duration = System.nanoTime() - startCalc;
                com.sentinel.observability.MetricsRegistry.recordCalculationDuration(calculator.getClass().getSimpleName(), duration);
                span.end();
            }
        }
        return computedMetrics;
    }

    public void shutdown() {
        scheduler.shutdown();
    }
}
