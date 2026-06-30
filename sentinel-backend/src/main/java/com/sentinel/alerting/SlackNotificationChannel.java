package com.sentinel.alerting;

import com.sentinel.model.Alert;
import com.sentinel.resilience.CircuitBreaker;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class SlackNotificationChannel implements NotificationChannel {

    private final String webhookUrl;
    private final HttpClient httpClient;
    private final CircuitBreaker<Void> circuitBreaker;

    public SlackNotificationChannel() {
        this.webhookUrl = System.getenv("SLACK_WEBHOOK_URL");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.circuitBreaker = new CircuitBreaker<>("SlackNotificationChannel");
    }

    @Override
    public void send(Alert alert) {
        if (webhookUrl == null || webhookUrl.isEmpty()) {
            return;
        }

        String jsonPayload = String.format("{\"text\": \"[%s] %s - %s\"}", 
            alert.severity(), alert.ruleName(), alert.message());

        circuitBreaker.execute(() -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(webhookUrl))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 400) {
                    throw new RuntimeException("Slack API returned " + response.statusCode());
                }
            } catch (Exception e) {
                throw new RuntimeException("Failed to send Slack notification", e);
            }
            return null;
        });
    }
}
