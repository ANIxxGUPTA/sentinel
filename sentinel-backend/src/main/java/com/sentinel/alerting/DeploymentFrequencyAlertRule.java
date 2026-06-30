package com.sentinel.alerting;

import com.sentinel.model.AlertSeverity;
import com.sentinel.model.MetricResult;

public class DeploymentFrequencyAlertRule implements AlertRule {

    @Override
    public String getRuleName() {
        return "Deployment Frequency Alert";
    }

    @Override
    public boolean evaluate(MetricResult metric) {
        if (!"Deployment Frequency".equals(metric.metricName())) {
            return false;
        }
        return metric.value() < 0.5; // WARNING if deploys/day < 0.5
    }

    @Override
    public AlertSeverity getSeverity(MetricResult metric) {
        return AlertSeverity.WARNING;
    }

    @Override
    public String buildMessage(MetricResult metric) {
        return "Deployment Frequency is low: " + metric.value() + " deploys/day for repo " + metric.repoName();
    }
}
