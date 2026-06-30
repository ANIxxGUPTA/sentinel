package com.sentinel.alerting;

import com.sentinel.model.Alert;
import com.sentinel.model.MetricResult;
import com.sentinel.repository.AlertRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertEngineTest {

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private NotificationChannel channel;

    private AlertEngine engine;

    @BeforeEach
    void setUp() {
        engine = new AlertEngine(Arrays.asList(new LeadTimeAlertRule()), alertRepository, Arrays.asList(channel));
    }

    @Test
    void testEvaluateTriggersAlert() {
        // Trigger a warning
        MetricResult metric = new MetricResult("Lead Time for Changes", 30.0, "hours", "repo", Instant.now(), Instant.now(), Instant.now(), null);

        engine.evaluate(Collections.singletonList(metric));

        verify(alertRepository, times(1)).save(any(Alert.class));
        verify(channel, times(1)).send(any(Alert.class));
    }

    @Test
    void testEvaluateNoAlert() {
        MetricResult metric = new MetricResult("Lead Time for Changes", 10.0, "hours", "repo", Instant.now(), Instant.now(), Instant.now(), null);

        engine.evaluate(Collections.singletonList(metric));

        verify(alertRepository, never()).save(any(Alert.class));
        verify(channel, never()).send(any(Alert.class));
    }
}
