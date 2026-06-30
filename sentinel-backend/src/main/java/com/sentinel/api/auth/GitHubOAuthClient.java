package com.sentinel.api.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.resilience.CircuitBreaker;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class GitHubOAuthClient {

    private final String clientId;
    private final String clientSecret;
    private final HttpClient httpClient;
    private final CircuitBreaker<String> tokenCircuitBreaker;
    private final CircuitBreaker<GitHubUser> profileCircuitBreaker;
    private final ObjectMapper objectMapper;

    public GitHubOAuthClient() {
        this.clientId = System.getenv("GITHUB_CLIENT_ID");
        this.clientSecret = System.getenv("GITHUB_CLIENT_SECRET");
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        this.tokenCircuitBreaker = new CircuitBreaker<>("GitHubOAuthClient_Token");
        this.profileCircuitBreaker = new CircuitBreaker<>("GitHubOAuthClient_Profile");
        this.objectMapper = new ObjectMapper();
    }

    public String exchangeCodeForToken(String code) {
        return tokenCircuitBreaker.execute(() -> {
            try {
                String payload = String.format("{\"client_id\":\"%s\",\"client_secret\":\"%s\",\"code\":\"%s\"}", clientId, clientSecret, code);
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create("https://github.com/login/oauth/access_token"))
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(payload))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 400) {
                    throw new RuntimeException("GitHub token exchange failed");
                }

                JsonNode node = objectMapper.readTree(response.body());
                return node.get("access_token").asText();
            } catch (Exception e) {
                throw new RuntimeException("Failed exchanging code for token", e);
            }
        });
    }

    public GitHubUser getUserProfile(String accessToken) {
        return profileCircuitBreaker.execute(() -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.github.com/user"))
                        .header("Authorization", "Bearer " + accessToken)
                        .header("Accept", "application/json")
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 400) {
                    throw new RuntimeException("GitHub user profile fetch failed");
                }

                JsonNode node = objectMapper.readTree(response.body());
                String login = node.has("login") ? node.get("login").asText() : "";
                String email = node.has("email") ? node.get("email").asText() : "";
                return new GitHubUser(login, email);
            } catch (Exception e) {
                throw new RuntimeException("Failed fetching user profile", e);
            }
        });
    }

    public record GitHubUser(String login, String email) {}
}
