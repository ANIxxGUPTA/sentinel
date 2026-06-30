package com.sentinel.analytics;

import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;
import com.sentinel.model.TimeWindow;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LeadTimeCalculatorTest {

    @Test
    void testCalculateMedianLeadTime() {
        LeadTimeCalculator calculator = new LeadTimeCalculator();
        Instant now = Instant.now();

        // 5 push events (simulated with first_commit_timestamp in payload)
        Event push1 = createEvent("push", now.minus(5, ChronoUnit.HOURS));
        Event push2 = createEvent("push", now.minus(4, ChronoUnit.HOURS));
        Event push3 = createEvent("push", now.minus(3, ChronoUnit.HOURS));
        Event push4 = createEvent("push", now.minus(2, ChronoUnit.HOURS));
        Event push5 = createEvent("push", now.minus(1, ChronoUnit.HOURS));
        
        // 1 deployment event matching push3's commit
        Instant deployTime = now;
        String deployPayload = "{\"first_commit_timestamp\":\"" + push3.timestamp().toString() + "\"}";
        Event deployment = new Event(UUID.randomUUID().toString(), "github", "deployment", "repo", "author", deployTime, deployPayload);

        List<Event> events = Arrays.asList(push1, push2, push3, push4, push5, deployment);

        MetricResult result = calculator.calculate(events, "repo", TimeWindow.LAST_7D);
        
        // Median of 1 item is the item itself. 
        // Lead time = deployTime - push3.timestamp() = 3 hours
        assertEquals(3.0, result.value(), 0.1);
        assertEquals("hours", result.unit());
    }

    private Event createEvent(String type, Instant timestamp) {
        return new Event(UUID.randomUUID().toString(), "github", type, "repo", "author", timestamp, "{}");
    }
}
