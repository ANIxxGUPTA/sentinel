package com.sentinel.resilience;

/*
 * INTERVIEW NOTE: This class implements the State / Proxy pattern. 
 * During an interview, be prepared to explain: 
 * (1) why this pattern was chosen over alternatives (elegantly handles transitioning between CLOSED, OPEN, and HALF_OPEN states without complex conditional logic), 
 * (2) what problem it solves here specifically (prevents cascading failures when upstream APIs like GitHub or Slack degrade), 
 * (3) how it would extend to a new [source/metric/calculator] (wrap any fragile network call with `.execute()`).
 */

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * A generic lock-free CircuitBreaker.
 * Implements a 3-state Finite State Machine (CLOSED, OPEN, HALF_OPEN) using AtomicReference.
 */
public class CircuitBreaker<T> {

    public enum State {
        CLOSED, OPEN, HALF_OPEN
    }

    private final AtomicReference<State> state = new AtomicReference<>(State.CLOSED);
    private final AtomicInteger failureCount = new AtomicInteger(0);
    private volatile Instant openedAt;
    private final String breakerName;

    private static final int FAILURE_THRESHOLD = 5;
    private static final long OPEN_DURATION_SECONDS = 30;

    public CircuitBreaker(String breakerName) {
        this.breakerName = breakerName;
        updateMetric(0);
    }

    private void updateMetric(int val) {
        com.sentinel.observability.MetricsRegistry.setCircuitBreakerState(breakerName, val);
    }

    public T execute(Supplier<T> supplier) {
        if (!isCallPermitted()) {
            throw new CircuitBreakerOpenException("Circuit breaker is OPEN");
        }

        try {
            T result = supplier.get();
            recordSuccess();
            return result;
        } catch (Exception e) {
            recordFailure();
            throw e;
        }
    }

    public State getState() {
        return state.get();
    }

    public boolean isCallPermitted() {
        State currentState = state.get();

        if (currentState == State.CLOSED) {
            return true;
        }

        if (currentState == State.OPEN) {
            if (Instant.now().isAfter(openedAt.plus(OPEN_DURATION_SECONDS, ChronoUnit.SECONDS))) {
                if (state.compareAndSet(State.OPEN, State.HALF_OPEN)) {
                    updateMetric(2);
                    return true;
                }
                // If CAS fails, another thread transitioned it. Re-evaluate.
                return state.get() == State.HALF_OPEN;
            }
            return false;
        }

        if (currentState == State.HALF_OPEN) {
            // In HALF_OPEN, we allow 1 trial call. To be strictly lock-free and allow only 1,
            // we'd typically need another atomic flag or we accept that multiple threads might attempt.
            // For simplicity, we permit calls in HALF_OPEN. The first one to complete decides the state.
            return true;
        }

        return false;
    }

    public void recordSuccess() {
        failureCount.set(0);
        if (state.get() == State.HALF_OPEN) {
            if (state.compareAndSet(State.HALF_OPEN, State.CLOSED)) {
                updateMetric(0);
            }
        }
    }

    public void recordFailure() {
        if (state.get() == State.CLOSED) {
            if (failureCount.incrementAndGet() >= FAILURE_THRESHOLD) {
                if (state.compareAndSet(State.CLOSED, State.OPEN)) {
                    openedAt = Instant.now();
                    updateMetric(1);
                }
            }
        } else if (state.get() == State.HALF_OPEN) {
            if (state.compareAndSet(State.HALF_OPEN, State.OPEN)) {
                openedAt = Instant.now();
                updateMetric(1);
            }
        }
    }
    
    public static class CircuitBreakerOpenException extends RuntimeException {
        public CircuitBreakerOpenException(String message) {
            super(message);
        }
    }
}
