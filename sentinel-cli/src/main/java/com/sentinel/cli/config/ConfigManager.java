package com.sentinel.cli.config;

import com.auth0.jwt.JWT;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class ConfigManager {

    private static final String DEFAULT_API_URL = "http://localhost:8080";
    private final Path configPath;
    private final ObjectMapper mapper = new ObjectMapper();

    public ConfigManager() {
        String home = System.getProperty("user.home");
        this.configPath = Paths.get(home, ".sentinel", "config.json");
    }

    public ConfigManager(Path configPath) {
        this.configPath = configPath;
    }

    public void saveToken(String token) throws IOException {
        DecodedJWT jwt = JWT.decode(token);
        Date expiresAt = jwt.getExpiresAt();

        Map<String, Object> config = loadConfig();
        config.put("token", token);
        config.put("tokenExpiresAt", expiresAt != null ? expiresAt.getTime() : null);

        Files.createDirectories(configPath.getParent());
        mapper.writeValue(configPath.toFile(), config);
    }

    public String getToken() {
        Map<String, Object> config = loadConfig();
        return (String) config.get("token");
    }

    public String getApiUrl() {
        Map<String, Object> config = loadConfig();
        return (String) config.getOrDefault("apiUrl", DEFAULT_API_URL);
    }

    public boolean isTokenValid() {
        Map<String, Object> config = loadConfig();
        String token = (String) config.get("token");
        Number expiresAt = (Number) config.get("tokenExpiresAt");

        if (token == null || expiresAt == null) {
            return false;
        }

        return System.currentTimeMillis() < expiresAt.longValue();
    }

    private Map<String, Object> loadConfig() {
        File file = configPath.toFile();
        if (file.exists()) {
            try {
                return mapper.readValue(file, Map.class);
            } catch (IOException e) {
                return new HashMap<>();
            }
        }
        return new HashMap<>();
    }
}
