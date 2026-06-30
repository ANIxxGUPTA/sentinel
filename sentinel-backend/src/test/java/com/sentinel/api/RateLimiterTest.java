package com.sentinel.api;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RateLimiterTest {

    private RateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        rateLimiter = new RateLimiter();
    }

    @AfterEach
    void tearDown() {
        rateLimiter.shutdown();
    }

    @Test
    void testRateLimiting() {
        // Consume all 500 tokens
        for (int i = 0; i < 500; i++) {
            assertTrue(rateLimiter.tryConsume(), "Should consume token " + i);
        }

        // 501st request should be rejected immediately
        assertFalse(rateLimiter.tryConsume(), "501st request should be rate limited");
    }
}
