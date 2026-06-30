package com.sentinel.analytics;

/*
 * INTERVIEW NOTE: This class implements the Strategy pattern. 
 * During an interview, be prepared to explain: 
 * (1) why this pattern was chosen over alternatives (avoids massive switch/if-else blocks for different metric logic), 
 * (2) what problem it solves here specifically (allows isolated testing and processing of DORA metrics), 
 * (3) how it would extend to a new [source/metric/calculator] (create a new class implementing this interface).
 */

import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;
import com.sentinel.model.TimeWindow;

import java.util.List;

/**
 * Strategy interface for metric calculation.
 * Implementations should be stateless.
 */
public interface MetricCalculator {
    MetricResult calculate(List<Event> events, String repoName, TimeWindow window);
}
