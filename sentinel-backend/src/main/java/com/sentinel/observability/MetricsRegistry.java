package com.sentinel.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import io.micrometer.prometheus.PrometheusConfig;
import io.micrometer.prometheus.PrometheusMeterRegistry;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public class MetricsRegistry {

    public static final PrometheusMeterRegistry registry = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
    private static final AtomicLong streamDepth = registry.gauge("sentinel_redis_stream_depth", new AtomicLong(0));
    private static ScheduledExecutorService scheduler;

    public static void startRedisPoller(String redisHost, int redisPort) {
        scheduler = Executors.newSingleThreadScheduledExecutor();
        RedisClient redisClient = RedisClient.create("redis://" + redisHost + ":" + redisPort);
        StatefulRedisConnection<String, String> connection = redisClient.connect();
        scheduler.scheduleAtFixedRate(() -> {
            try {
                long length = connection.sync().xlen("sentinel:events");
                streamDepth.set(length);
            } catch (Exception e) {
                // Ignore or log connection issues during polling
            }
        }, 0, 30, TimeUnit.SECONDS);
    }

    public static void incrementIngestedTotal(String sourceType, String eventType) {
        Counter.builder("sentinel_events_ingested_total")
                .tag("source_type", sourceType != null ? sourceType : "unknown")
                .tag("event_type", eventType != null ? eventType : "unknown")
                .register(registry)
                .increment();
    }

    public static void recordProcessingDuration(String subscriber, long durationNanos) {
        Timer.builder("sentinel_events_processing_duration_seconds")
                .tag("subscriber", subscriber)
                .register(registry)
                .record(durationNanos, TimeUnit.NANOSECONDS);
    }

    public static void recordCalculationDuration(String metricName, long durationNanos) {
        Timer.builder("sentinel_analytics_calculation_duration_seconds")
                .tag("metric_name", metricName)
                .register(registry)
                .record(durationNanos, TimeUnit.NANOSECONDS);
    }

    public static void recordAlertFired(String severity, String ruleName) {
        Counter.builder("sentinel_alerts_fired_total")
                .tag("severity", severity)
                .tag("rule_name", ruleName)
                .register(registry)
                .increment();
    }

    public static void recordApiRequestDuration(String method, String path, int status, long durationNanos) {
        Timer.builder("sentinel_api_request_duration_seconds")
                .tag("method", method)
                .tag("path", path)
                .tag("status", String.valueOf(status))
                .register(registry)
                .record(durationNanos, TimeUnit.NANOSECONDS);
    }

    public static void setCircuitBreakerState(String breakerName, int stateValue) {
        // 0=CLOSED, 1=OPEN, 2=HALF_OPEN
        registry.gauge("sentinel_circuit_breaker_state", io.micrometer.core.instrument.Tags.of("breaker_name", breakerName), new AtomicLong(stateValue)).set(stateValue);
    }
}
