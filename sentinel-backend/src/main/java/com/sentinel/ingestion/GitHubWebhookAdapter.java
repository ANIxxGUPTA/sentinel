package com.sentinel.ingestion;

import com.sentinel.model.Event;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.UUID;

/**
 * Adapter for handling GitHub webhooks.
 * Validates HMAC-SHA256 signatures against the GITHUB_WEBHOOK_SECRET environment variable.
 */
public class GitHubWebhookAdapter implements IngestionAdapter {

    private final String secret;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public GitHubWebhookAdapter() {
        this(System.getenv("GITHUB_WEBHOOK_SECRET"));
    }

    public GitHubWebhookAdapter(String secret) {
        if (secret == null) {
            throw new IllegalStateException("GITHUB_WEBHOOK_SECRET environment variable is not set");
        }
        this.secret = secret;
    }

    @Override
    public String getSourceType() {
        return "github";
    }

    @Override
    public void validatePayload(String payload, String signature) {
        if (signature == null || !signature.startsWith("sha256=")) {
            throw new IllegalArgumentException("Invalid signature format");
        }
        
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(), "HmacSHA256");
            mac.init(secretKeySpec);
            byte[] hash = mac.doFinal(payload.getBytes());
            
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            
            String expectedSignature = "sha256=" + hexString.toString();
            if (!expectedSignature.equals(signature)) {
                throw new IllegalArgumentException("Signature validation failed");
            }
        } catch (Exception e) {
            throw new RuntimeException("Error validating signature", e);
        }
    }

    @Override
    public Event parse(String payload) {
        try {
            JsonNode node = objectMapper.readTree(payload);
            String repoName = node.path("repository").path("full_name").asText(null);
            String authorEmail = node.path("sender").path("login").asText(null);
            
            String eventType = node.has("pull_request") ? "pull_request" : 
                               node.has("commits") ? "push" : "unknown";

            return new Event(
                UUID.randomUUID().toString(),
                getSourceType(),
                eventType,
                repoName,
                authorEmail,
                Instant.now(),
                payload
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse GitHub payload", e);
        }
    }
}
