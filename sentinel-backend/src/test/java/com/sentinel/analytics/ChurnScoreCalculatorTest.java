package com.sentinel.analytics;

import com.sentinel.model.Event;
import com.sentinel.model.MetricResult;
import com.sentinel.model.TimeWindow;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ChurnScoreCalculatorTest {

    @Test
    void testCalculateChurnScore() {
        ChurnScoreCalculator calculator = new ChurnScoreCalculator();
        Instant now = Instant.now();

        // src/Main.java modified in 4 commits.
        Event push1 = createEvent(now, "{\"commits\": [{\"id\":\"c1\", \"modified\":[\"src/Main.java\"]}]}");
        Event push2 = createEvent(now, "{\"commits\": [{\"id\":\"c2\", \"modified\":[\"src/Main.java\"]}]}");
        Event push3 = createEvent(now, "{\"commits\": [{\"id\":\"c3\", \"modified\":[\"src/Main.java\"]}]}");
        Event push4 = createEvent(now, "{\"commits\": [{\"id\":\"c4\", \"modified\":[\"src/Main.java\"]}]}");
        
        // src/Utils.java modified in 1 commit.
        Event push5 = createEvent(now, "{\"commits\": [{\"id\":\"c5\", \"modified\":[\"src/Utils.java\"]}]}");

        List<Event> events = Arrays.asList(push1, push2, push3, push4, push5);

        MetricResult result = calculator.calculate(events, "repo", TimeWindow.LAST_7D);
        
        // Highest churn should be 4
        assertEquals(4.0, result.value());
        
        // Check if metadata contains the file
        assertTrue(result.metadata().contains("\"file\":\"src/Main.java\""));
        assertTrue(result.metadata().contains("\"touchCount\":4"));
    }

    private void assertEquals(double expected, double actual) {
        if (Math.abs(expected - actual) > 0.001) {
            throw new AssertionError("Expected " + expected + " but got " + actual);
        }
    }

    private Event createEvent(Instant timestamp, String payload) {
        return new Event(UUID.randomUUID().toString(), "github", "push", "repo", "author", timestamp, payload);
    }
}
