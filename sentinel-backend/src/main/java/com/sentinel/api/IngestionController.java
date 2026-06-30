package com.sentinel.api;

import com.sentinel.eventbus.EventProducer;
import com.sentinel.ingestion.IngestionAdapter;
import com.sentinel.ingestion.IngestionSourceFactory;
import com.sentinel.model.Event;
import io.javalin.Javalin;
import io.javalin.http.Context;
import com.sentinel.observability.MetricsRegistry;
import com.sentinel.observability.TracingConfig;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.context.Scope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;

/**
 * Javalin HTTP endpoints for ingesting events.
 * Implements rate limiting and delegates parsing and publishing to respective components.
 */
public class IngestionController {

    private static final Logger logger = LoggerFactory.getLogger(IngestionController.class);

    private final IngestionSourceFactory factory;
    private final EventProducer eventProducer;
    private final RateLimiter rateLimiter;

    public IngestionController(IngestionSourceFactory factory, EventProducer eventProducer) {
        this.factory = factory;
        this.eventProducer = eventProducer;
        this.rateLimiter = new RateLimiter();
    }

    public void registerRoutes(Javalin app) {
        app.post("/api/webhooks/github", this::handleGitHubWebhook);
        app.post("/api/webhooks/ci", this::handleCIPipeline);
        app.post("/api/events", this::handleCustomSDK);
    }

    private void handleGitHubWebhook(Context ctx) {
        processRequest(ctx, "github", ctx.header("X-Hub-Signature-256"));
    }

    private void handleCIPipeline(Context ctx) {
        processRequest(ctx, "ci", ctx.header("X-CI-Signature"));
    }

    private void handleCustomSDK(Context ctx) {
        processRequest(ctx, "custom", ctx.header("X-Custom-Signature"));
    }

    private void processRequest(Context ctx, String sourceType, String signature) {
        if (!rateLimiter.tryConsume()) {
            ctx.status(429).result("Rate limit exceeded");
            return;
        }

        String payload = ctx.body();
        IngestionAdapter adapter = factory.getAdapter(sourceType);

        try {
            adapter.validatePayload(payload, signature);
        } catch (Exception e) {
            ctx.status(400).result("Invalid signature: " + e.getMessage());
            return;
        }

        ctx.status(202).result("Accepted");

        CompletableFuture.runAsync(() -> {
            Span span = TracingConfig.getTracer().spanBuilder("webhook.receive")
                    .setAttribute("source_type", sourceType)
                    .startSpan();
            try (Scope scope = span.makeCurrent()) {
                Event event = adapter.parse(payload);
                span.setAttribute("event_type", event.eventType());
                span.setAttribute("repo_name", event.repoName());
                MetricsRegistry.incrementIngestedTotal(sourceType, event.eventType());

                eventProducer.publish(event);
                logger.info("Successfully ingested event ID: {}", event.eventId());
            } catch (Exception e) {
                span.recordException(e);
                logger.error("Failed to process event: {}", e.getMessage(), e);
            } finally {
                span.end();
            }
        });
    }
}
