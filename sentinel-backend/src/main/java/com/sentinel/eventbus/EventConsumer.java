package com.sentinel.eventbus;

/*
 * INTERVIEW NOTE: This class implements the Pub/Sub Observer pattern. 
 * During an interview, be prepared to explain: 
 * (1) why this pattern was chosen over alternatives (decouples event ingestion from heavy processing like analytics and alerting), 
 * (2) what problem it solves here specifically (allows horizontal scaling of worker nodes reading from Redis Streams without blocking the webhook API), 
 * (3) how it would extend to a new [source/metric/calculator] (register a new EventSubscriber instance that listens to the stream).
 */

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sentinel.model.Event;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.sentinel.observability.MetricsRegistry;
import com.sentinel.observability.TracingConfig;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanBuilder;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import io.lettuce.core.Consumer;
import io.lettuce.core.StreamMessage;
import io.lettuce.core.XReadArgs;
import io.lettuce.core.XReadArgs.StreamOffset;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import com.sentinel.eventbus.subscribers.EventSubscriber;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Consumes events from the Redis Stream using XREADGROUP.
 * Utilizes a ThreadPoolExecutor to notify registered EventSubscribers (Observer pattern).
 */
public class EventConsumer {

    private final StatefulRedisConnection<String, String> connection;
    private final ThreadPoolExecutor executor;
    private final List<EventSubscriber> subscribers = new ArrayList<>();
    private final ObjectMapper objectMapper;
    private final String streamName = "sentinel:events";
    private final String groupName = "sentinel-processors";
    private volatile boolean isRunning = true;
    private CountDownLatch shutdownLatch;

    public EventConsumer(StatefulRedisConnection<String, String> connection) {
        this.connection = connection;
        this.executor = new ThreadPoolExecutor(
                16, 16,
                0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(1000),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        setupConsumerGroup();
    }

    private void setupConsumerGroup() {
        RedisCommands<String, String> sync = connection.sync();
        try {
            sync.xgroupCreate(XReadArgs.StreamOffset.from(streamName, "0-0"), groupName);
        } catch (Exception e) {
            // Ignore if group already exists (BUSYGROUP)
            if (!e.getMessage().contains("BUSYGROUP")) {
                throw e;
            }
        }
    }

    public void registerSubscriber(EventSubscriber subscriber) {
        subscribers.add(subscriber);
    }

    public void startConsuming() {
        shutdownLatch = new CountDownLatch(1);
        Thread consumerThread = new Thread(() -> {
            RedisCommands<String, String> sync = connection.sync();
            while (isRunning) {
                try {
                    List<StreamMessage<String, String>> messages = sync.xreadgroup(
                            Consumer.from(groupName, "consumer-1"),
                            XReadArgs.Builder.block(Duration.ofSeconds(1)),
                            StreamOffset.lastConsumed(streamName)
                    );

                    for (StreamMessage<String, String> message : messages) {
                        String payloadStr = message.getBody().get("payload");
                        if (payloadStr != null) {
                            Event event = objectMapper.readValue(payloadStr, Event.class);
                            executor.submit(() -> notifySubscribers(event, message.getBody()));
                        }
                        sync.xack(streamName, groupName, message.getId());
                    }
                } catch (Exception e) {
                    if (isRunning) {
                        System.err.println("Error reading from stream: " + e.getMessage());
                        try { Thread.sleep(1000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
                    }
                }
            }
            shutdownLatch.countDown();
        });
        consumerThread.start();
    }

    private static final Logger logger = LoggerFactory.getLogger(EventConsumer.class);

    private void notifySubscribers(Event event, java.util.Map<String, String> headers) {
        Context extractedContext = TracingConfig.getOpenTelemetry().getPropagators().getTextMapPropagator()
                .extract(Context.current(), headers, TracingConfig.getter());

        for (EventSubscriber subscriber : subscribers) {
            Span span = TracingConfig.getTracer().spanBuilder("event.process")
                    .setParent(extractedContext)
                    .setAttribute("subscriber", subscriber.getClass().getSimpleName())
                    .startSpan();

            long start = System.nanoTime();
            try (Scope scope = span.makeCurrent()) {
                subscriber.onEvent(event);
            } catch (Exception e) {
                span.recordException(e);
                logger.error("Subscriber failed to process event: {}", e.getMessage(), e);
            } finally {
                long duration = System.nanoTime() - start;
                MetricsRegistry.recordProcessingDuration(subscriber.getClass().getSimpleName(), duration);
                span.end();
            }
        }
    }

    public void shutdown() throws InterruptedException {
        isRunning = false;
        if (shutdownLatch != null) {
            shutdownLatch.await(5, TimeUnit.SECONDS);
        }
        executor.shutdown();
        if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
            executor.shutdownNow();
        }
    }
}
