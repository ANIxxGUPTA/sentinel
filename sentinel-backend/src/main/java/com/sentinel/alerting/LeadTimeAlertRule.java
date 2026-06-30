package com.sentinel.alerting;

import com.sentinel.model.AlertSeverity;
import com.sentinel.model.MetricResult;

public class LeadTimeAlertRule implements AlertRule {

    @Override
    public String getRuleName() {
        return "Lead Time Alert";
    }

    @Override
    public boolean evaluate(MetricResult metric) {
        if (!"Lead Time for Changes".equals(metric.metricName())) {
            return false;
        }
        return metric.value() > 24.0;
    }

    @Override
    public AlertSeverity getSeverity(MetricResult metric) {
        if (metric.value() > 72.0) {
            return AlertSeverity.CRITICAL;
        }
        return AlertSeverity.WARNING;
    }

    @Override
    public String buildMessage(MetricResult metric) {
        return "Lead time is high: " + metric.value() + " hours for repo " + metric.repoName();
    }
}
