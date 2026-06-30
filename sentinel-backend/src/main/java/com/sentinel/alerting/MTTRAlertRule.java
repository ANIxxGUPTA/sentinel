package com.sentinel.alerting;

import com.sentinel.model.AlertSeverity;
import com.sentinel.model.MetricResult;

public class MTTRAlertRule implements AlertRule {

    @Override
    public String getRuleName() {
        return "MTTR Alert";
    }

    @Override
    public boolean evaluate(MetricResult metric) {
        if (!"MTTR".equals(metric.metricName())) {
            return false;
        }
        return metric.value() > 240.0; // CRITICAL if > 240 minutes
    }

    @Override
    public AlertSeverity getSeverity(MetricResult metric) {
        return AlertSeverity.CRITICAL;
    }

    @Override
    public String buildMessage(MetricResult metric) {
        return "MTTR is exceptionally high: " + metric.value() + " minutes for repo " + metric.repoName();
    }
}
