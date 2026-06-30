package com.sentinel.alerting;

import com.sentinel.model.Alert;
import com.sentinel.model.MetricResult;
import com.sentinel.repository.AlertRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AlertEngine {

    private final List<AlertRule> rules;
    private final AlertRepository alertRepository;
    private final List<NotificationChannel> channels;

    public AlertEngine(List<AlertRule> rules, AlertRepository alertRepository, List<NotificationChannel> channels) {
        this.rules = rules;
        this.alertRepository = alertRepository;
        this.channels = channels;
    }

    public void evaluate(List<MetricResult> metrics) {
        List<Alert> triggeredAlerts = new ArrayList<>();

        for (MetricResult metric : metrics) {
            for (AlertRule rule : rules) {
                if (rule.evaluate(metric)) {
                    Alert alert = new Alert(
                            UUID.randomUUID().toString(),
                            metric.repoName(),
                            rule.getRuleName(),
                            rule.getSeverity(metric),
                            rule.buildMessage(metric),
                            Instant.now(),
                            "OPEN"
                    );
                    triggeredAlerts.add(alert);
                    com.sentinel.observability.MetricsRegistry.recordAlertFired(alert.severity().name(), alert.ruleName());
                }
            }
        }

        for (Alert alert : triggeredAlerts) {
            try {
                alertRepository.save(alert);
            } catch (Exception e) {
                System.err.println("Error saving alert: " + e.getMessage());
            }

            for (NotificationChannel channel : channels) {
                try {
                    channel.send(alert);
                } catch (Exception e) {
                    System.err.println("Error sending alert to channel: " + e.getMessage());
                }
            }
        }
    }
}
