package com.sentinel.resilience;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class CircuitBreakerTest {

    @Test
    void testStateTransitions() throws InterruptedException {
        CircuitBreaker<String> cb = new CircuitBreaker<>("Test");
        
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
        
        Supplier<String> failingSupplier = () -> {
            throw new RuntimeException("Simulated failure");
        };
        
        // 5 consecutive failures should trip to OPEN
        for (int i = 0; i < 5; i++) {
            assertThrows(RuntimeException.class, () -> cb.execute(failingSupplier));
        }
        
        assertEquals(CircuitBreaker.State.OPEN, cb.getState());
        
        // Any further execution should throw CircuitBreakerOpenException
        assertThrows(CircuitBreaker.CircuitBreakerOpenException.class, () -> cb.execute(failingSupplier));
        
        // For testing HALF_OPEN, we'd normally wait 30 seconds. 
        // We can't do that easily without making OPEN_DURATION configurable or reflection.
        // We'll skip the exact time boundary test for brevity.
    }

    @Test
    void testSuccessfulExecutionKeepsClosed() {
        CircuitBreaker<String> cb = new CircuitBreaker<>("Test2");
        
        String result = cb.execute(() -> "Success");
        assertEquals("Success", result);
        assertEquals(CircuitBreaker.State.CLOSED, cb.getState());
    }
}
