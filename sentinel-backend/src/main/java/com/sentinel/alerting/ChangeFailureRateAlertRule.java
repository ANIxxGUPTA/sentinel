package com.sentinel.alerting;

import com.sentinel.model.AlertSeverity;
import com.sentinel.model.MetricResult;

public class ChangeFailureRateAlertRule implements AlertRule {

    @Override
    public String getRuleName() {
        return "Change Failure Rate Alert";
    }

    @Override
    public boolean evaluate(MetricResult metric) {
        if (!"Change Failure Rate".equals(metric.metricName())) {
            return false;
        }
        return metric.value() > 5.0; // WARNING if > 5%, CRITICAL if > 15%
    }

    @Override
    public AlertSeverity getSeverity(MetricResult metric) {
        if (metric.value() > 15.0) {
            return AlertSeverity.CRITICAL;
        }
        return AlertSeverity.WARNING;
    }

    @Override
    public String buildMessage(MetricResult metric) {
        return "Change Failure Rate is " + metric.value() + "% for repo " + metric.repoName();
    }
}
