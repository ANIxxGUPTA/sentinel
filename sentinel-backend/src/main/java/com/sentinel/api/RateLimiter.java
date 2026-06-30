package com.sentinel.api;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Custom token bucket rate limiter using AtomicLong and scheduled reset.
 * Limits to 500 requests per second.
 */
public class RateLimiter {
    private final AtomicLong tokens;
    private final long maxTokens = 500;
    private final ScheduledExecutorService scheduler;

    public RateLimiter() {
        this.tokens = new AtomicLong(maxTokens);
        this.scheduler = Executors.newScheduledThreadPool(1);
        
        // Refill the bucket every second
        this.scheduler.scheduleAtFixedRate(() -> {
            tokens.set(maxTokens);
        }, 1, 1, TimeUnit.SECONDS);
    }

    /**
     * Attempts to consume a token.
     * @return true if token was consumed, false if bucket is empty (rate limited)
     */
    public boolean tryConsume() {
        long current = tokens.get();
        while (current > 0) {
            if (tokens.compareAndSet(current, current - 1)) {
                return true;
            }
            current = tokens.get();
        }
        return false;
    }

    public void shutdown() {
        scheduler.shutdown();
    }
}
