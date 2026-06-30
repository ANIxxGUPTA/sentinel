package com.sentinel.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.model.DoraMetrics;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.sync.RedisCommands;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import io.lettuce.core.support.ConnectionPoolSupport;

public class MetricsCache {

    private final GenericObjectPool<StatefulRedisConnection<String, String>> pool;
    private final ObjectMapper objectMapper;

    public MetricsCache(String redisHost, int redisPort) {
        RedisClient redisClient = RedisClient.create("redis://" + redisHost + ":" + redisPort);
        GenericObjectPoolConfig<StatefulRedisConnection<String, String>> poolConfig = new GenericObjectPoolConfig<>();
        poolConfig.setMaxTotal(16);
        this.pool = ConnectionPoolSupport.createGenericObjectPool(redisClient::connect, poolConfig);
        this.objectMapper = new ObjectMapper();
    }

    public DoraMetrics getDoraMetrics(String repoName, String window) {
        String key = "cache:dora:" + repoName + ":" + window;
        try (StatefulRedisConnection<String, String> connection = pool.borrowObject()) {
            RedisCommands<String, String> sync = connection.sync();
            String cached = sync.get(key);
            if (cached != null) {
                return objectMapper.readValue(cached, DoraMetrics.class);
            }
        } catch (Exception e) {
            System.err.println("Cache read error: " + e.getMessage());
        }
        return null;
    }

    public void setDoraMetrics(String repoName, String window, DoraMetrics metrics) {
        String key = "cache:dora:" + repoName + ":" + window;
        try (StatefulRedisConnection<String, String> connection = pool.borrowObject()) {
            RedisCommands<String, String> sync = connection.sync();
            String json = objectMapper.writeValueAsString(metrics);
            sync.setex(key, 60, json);
        } catch (Exception e) {
            System.err.println("Cache write error: " + e.getMessage());
        }
    }

    public void invalidate(String repoName) {
        // Simple invalidation strategy (would require KEYS or maintaining a set of keys in prod, but for simplicity, let's invalidate common windows)
        String[] windows = {"LAST_7D", "LAST_30D", "LAST_24H"};
        try (StatefulRedisConnection<String, String> connection = pool.borrowObject()) {
            RedisCommands<String, String> sync = connection.sync();
            for (String window : windows) {
                sync.del("cache:dora:" + repoName + ":" + window);
            }
        } catch (Exception e) {
            System.err.println("Cache invalidation error: " + e.getMessage());
        }
    }
}
