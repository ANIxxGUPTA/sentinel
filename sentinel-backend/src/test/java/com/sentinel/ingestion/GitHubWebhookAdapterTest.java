package com.sentinel.ingestion;

import com.sentinel.model.Event;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import static org.junit.jupiter.api.Assertions.*;

class GitHubWebhookAdapterTest {

    private GitHubWebhookAdapter adapter;
    private final String testSecret = "test_secret";

    @BeforeEach
    void setUp() {
        adapter = new GitHubWebhookAdapter(testSecret);
    }

    @Test
    void testValidSignature() throws Exception {
        String payload = "{\"action\": \"opened\"}";
        String signature = generateSignature(payload, testSecret);
        assertDoesNotThrow(() -> adapter.validatePayload(payload, signature));
    }

    @Test
    void testInvalidSignatureThrowsException() {
        String payload = "{\"action\": \"opened\"}";
        String invalidSignature = "sha256=invalidhash";
        assertThrows(RuntimeException.class, () -> adapter.validatePayload(payload, invalidSignature));
    }

    @Test
    void testParsePushEvent() {
        String payload = "{\"commits\": [{\"id\": \"123\"}], \"repository\": {\"full_name\": \"test/repo\"}, \"sender\": {\"login\": \"testuser\"}}";
        Event event = adapter.parse(payload);
        
        assertEquals("github", event.sourceType());
        assertEquals("push", event.eventType());
        assertEquals("test/repo", event.repoName());
        assertEquals("testuser", event.authorEmail());
        assertNotNull(event.eventId());
        assertNotNull(event.timestamp());
    }

    private String generateSignature(String payload, String secret) throws Exception {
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
        return "sha256=" + hexString.toString();
    }
}
