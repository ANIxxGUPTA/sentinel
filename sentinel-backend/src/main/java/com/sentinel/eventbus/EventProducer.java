package com.sentinel.eventbus;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sentinel.model.Event;
import com.sentinel.observability.TracingConfig;
import io.opentelemetry.api.trace.Span;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.async.RedisAsyncCommands;

import java.util.Map;

/**
 * Produces Event objects to the Redis Stream.
 */
public class EventProducer {

    private final StatefulRedisConnection<String, String> connection;
    private final ObjectMapper objectMapper;
    private final String streamName = "sentinel:events";

    public EventProducer(StatefulRedisConnection<String, String> connection) {
        this.connection = connection;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    public void publish(Event event) {
        Span span = TracingConfig.getTracer().spanBuilder("redis.xadd").startSpan();
        try (io.opentelemetry.context.Scope scope = span.makeCurrent()) {
            String jsonPayload = objectMapper.writeValueAsString(event);
            
            // Inject context into headers map
            java.util.Map<String, String> headers = new java.util.HashMap<>();
            headers.put("payload", jsonPayload);
            TracingConfig.getOpenTelemetry().getPropagators().getTextMapPropagator()
                .inject(io.opentelemetry.context.Context.current(), headers, TracingConfig.setter());

            RedisAsyncCommands<String, String> async = connection.async();
            async.xadd(streamName, headers)
                 .exceptionally(ex -> {
                     span.recordException(ex);
                     System.err.println("Error publishing to Redis Stream: " + ex.getMessage());
                     return null;
                 });
        } catch (Exception e) {
            span.recordException(e);
            throw new RuntimeException("Failed to serialize event", e);
        } finally {
            span.end();
        }
    }
}
