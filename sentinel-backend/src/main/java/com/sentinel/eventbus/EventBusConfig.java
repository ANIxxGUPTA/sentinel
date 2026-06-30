package com.sentinel.eventbus;

import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;

/**
 * Configuration for connecting to the Redis Event Bus.
 */
public class EventBusConfig {
    
    private final RedisClient redisClient;

    public EventBusConfig() {
        String redisUrl = System.getenv("REDIS_URL");
        if (redisUrl == null) {
            redisUrl = "redis://localhost:6379";
        }
        this.redisClient = RedisClient.create(redisUrl);
    }

    public RedisClient getRedisClient() {
        return redisClient;
    }

    public StatefulRedisConnection<String, String> connect() {
        return redisClient.connect();
    }

    public void shutdown() {
        redisClient.shutdown();
    }
}
