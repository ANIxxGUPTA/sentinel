package com.sentinel.eventbus.subscribers;

import com.sentinel.alerting.AlertEngine;
import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;

import java.util.List;

/**
 * Subscriber that evaluates metrics against alert rules.
 */
public class AlertSubscriber implements EventSubscriber {

    private final AlertEngine alertEngine;

    public AlertSubscriber(AlertEngine alertEngine) {
        this.alertEngine = alertEngine;
    }

    @Override
    public void onEvent(Event event) {
        // As a phase 1 stub replacement, this class itself could listen to events.
        // However, the prompt specifically specifies "After each batch of MetricResults from AnalyticsEngine, call AlertEngine.evaluate()".
        // To implement this, we expose a method here that AnalyticsSubscriber or the system calls:
    }

    public void onMetricsCalculated(List<MetricResult> results) {
        alertEngine.evaluate(results);
    }
}
