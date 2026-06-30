package com.sentinel.alerting;

import com.sentinel.model.AlertSeverity;
import com.sentinel.model.MetricResult;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class LeadTimeAlertRuleTest {

    private final LeadTimeAlertRule rule = new LeadTimeAlertRule();

    @Test
    void testNoAlert() {
        MetricResult metric = createMetric(10.0);
        assertFalse(rule.evaluate(metric));
    }

    @Test
    void testWarningAlert() {
        MetricResult metric = createMetric(30.0);
        assertTrue(rule.evaluate(metric));
        assertEquals(AlertSeverity.WARNING, rule.getSeverity(metric));
    }

    @Test
    void testCriticalAlert() {
        MetricResult metric = createMetric(80.0);
        assertTrue(rule.evaluate(metric));
        assertEquals(AlertSeverity.CRITICAL, rule.getSeverity(metric));
    }

    private MetricResult createMetric(double value) {
        return new MetricResult("Lead Time for Changes", value, "hours", "repo", Instant.now(), Instant.now(), Instant.now(), null);
    }
}
