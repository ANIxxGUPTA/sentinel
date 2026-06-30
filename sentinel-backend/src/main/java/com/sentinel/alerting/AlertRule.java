package com.sentinel.alerting;

import com.sentinel.model.AlertSeverity;
import com.sentinel.model.MetricResult;

/**
 * Interface defining an alert rule based on a MetricResult.
 */
public interface AlertRule {
    String getRuleName();
    boolean evaluate(MetricResult metric);
    AlertSeverity getSeverity(MetricResult metric);
    String buildMessage(MetricResult metric);
}
