package com.sentinel.cli.config;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class ConfigManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void testSaveAndReadToken() throws Exception {
        Path configPath = tempDir.resolve("config.json");
        ConfigManager manager = new ConfigManager(configPath);

        long exp = System.currentTimeMillis() + 3600000; // 1 hour
        String token = JWT.create()
                .withExpiresAt(new Date(exp))
                .sign(Algorithm.none());

        manager.saveToken(token);

        assertEquals(token, manager.getToken());
        assertTrue(manager.isTokenValid());
    }

    @Test
    void testExpiredToken() throws Exception {
        Path configPath = tempDir.resolve("config.json");
        ConfigManager manager = new ConfigManager(configPath);

        long exp = System.currentTimeMillis() - 3600000; // expired 1 hour ago
        String token = JWT.create()
                .withExpiresAt(new Date(exp))
                .sign(Algorithm.none());

        manager.saveToken(token);
        
        assertFalse(manager.isTokenValid());
    }
}
