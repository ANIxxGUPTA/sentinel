package com.sentinel.cli.http;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.cli.config.ConfigManager;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ApiClient {

    private final HttpClient client;
    private final ConfigManager configManager;
    private final ObjectMapper mapper;

    public ApiClient(ConfigManager configManager) {
        this.configManager = configManager;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.mapper = new ObjectMapper();
    }

    public String get(String path) {
        if (!configManager.isTokenValid()) {
            System.err.println("Session expired or not logged in. Please run 'sentinel login'");
            System.exit(1);
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(configManager.getApiUrl() + path))
                    .header("Authorization", "Bearer " + configManager.getToken())
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return handleResponse(response);
        } catch (Exception e) {
            System.err.println("Network error: " + e.getMessage());
            System.exit(1);
            return null;
        }
    }

    private String handleResponse(HttpResponse<String> response) {
        int status = response.statusCode();
        if (status == 200) {
            return response.body();
        } else if (status == 401) {
            System.err.println("Unauthorized: Token rejected. Please run 'sentinel login'");
            System.exit(1);
        } else if (status == 404) {
            System.err.println("Not Found: " + extractErrorMessage(response.body()));
            System.exit(1);
        } else if (status >= 500) {
            System.err.println("Server Error: " + extractErrorMessage(response.body()));
            System.exit(1);
        } else {
            System.err.println("Error " + status + ": " + extractErrorMessage(response.body()));
            System.exit(1);
        }
        return null;
    }

    private String extractErrorMessage(String body) {
        try {
            var node = mapper.readTree(body);
            if (node.has("errorId")) {
                return node.get("error").asText() + " (Error ID: " + node.get("errorId").asText() + ")";
            }
            if (node.has("error")) {
                return node.get("error").asText();
            }
        } catch (Exception e) {
            // ignore
        }
        return body;
    }
}
