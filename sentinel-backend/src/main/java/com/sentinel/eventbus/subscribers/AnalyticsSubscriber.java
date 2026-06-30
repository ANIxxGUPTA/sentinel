package com.sentinel.eventbus.subscribers;

import com.sentinel.analytics.AnalyticsEngine;
import com.sentinel.model.Event;
import com.sentinel.model.TimeWindow;
import com.sentinel.repository.EventRepository;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Subscriber that triggers the Analytics Engine.
 * Saves events to the EventRepository.
 * Every 100 events, it asynchronously triggers metric calculation.
 */
public class AnalyticsSubscriber implements EventSubscriber {

    private final EventRepository eventRepository;
    private final AnalyticsEngine analyticsEngine;
    private final AlertSubscriber alertSubscriber;
    private final AtomicInteger eventCounter = new AtomicInteger(0);

    public AnalyticsSubscriber(EventRepository eventRepository, AnalyticsEngine analyticsEngine, AlertSubscriber alertSubscriber) {
        this.eventRepository = eventRepository;
        this.analyticsEngine = analyticsEngine;
        this.alertSubscriber = alertSubscriber;
    }

    @Override
    public void onEvent(Event event) {
        eventRepository.save(event);
        
        if (eventCounter.incrementAndGet() % 100 == 0) {
            // Trigger Analytics Engine asynchronously
            CompletableFuture.runAsync(() -> {
                try {
                    // We calculate metrics for the repository of the 100th event
                    List<com.sentinel.model.MetricResult> results = analyticsEngine.calculateAll(event.repoName(), TimeWindow.LAST_7D);
                    if (alertSubscriber != null) {
                        alertSubscriber.onMetricsCalculated(results);
                    }
                } catch (Exception e) {
                    System.err.println("Error running async analytics: " + e.getMessage());
                }
            });
        }
    }
}
