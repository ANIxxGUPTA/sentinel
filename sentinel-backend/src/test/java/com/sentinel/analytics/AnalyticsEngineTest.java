package com.sentinel.analytics;

import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;
import com.sentinel.model.TimeWindow;
import com.sentinel.repository.EventRepository;
import com.sentinel.repository.MetricRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsEngineTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private MetricRepository metricRepository;

    @Mock
    private MetricCalculator calculator1;

    @Mock
    private MetricCalculator calculator2;

    private AnalyticsEngine engine;

    @BeforeEach
    void setUp() {
        List<MetricCalculator> calculators = Arrays.asList(calculator1, calculator2);
        engine = new AnalyticsEngine(calculators, eventRepository, metricRepository);
    }

    @Test
    void testCalculateAll() {
        String repoName = "test/repo";
        List<Event> mockEvents = Arrays.asList(); // Empty for test
        
        when(eventRepository.findByRepoAndTimeRange(eq(repoName), any(), any())).thenReturn(mockEvents);
        
        MetricResult res1 = new MetricResult("Metric1", 1.0, "unit", repoName, null, null, null, null);
        MetricResult res2 = new MetricResult("Metric2", 2.0, "unit", repoName, null, null, null, null);
        
        when(calculator1.calculate(eq(mockEvents), eq(repoName), eq(TimeWindow.LAST_7D))).thenReturn(res1);
        when(calculator2.calculate(eq(mockEvents), eq(repoName), eq(TimeWindow.LAST_7D))).thenReturn(res2);

        engine.calculateAll(repoName, TimeWindow.LAST_7D);

        verify(calculator1, times(1)).calculate(any(), any(), any());
        verify(calculator2, times(1)).calculate(any(), any(), any());
        
        ArgumentCaptor<MetricResult> captor = ArgumentCaptor.forClass(MetricResult.class);
        verify(metricRepository, times(2)).save(captor.capture());
        
        List<MetricResult> savedResults = captor.getAllValues();
        assertEquals(2, savedResults.size());
        assertEquals("Metric1", savedResults.get(0).metricName());
        assertEquals("Metric2", savedResults.get(1).metricName());
    }
}
