package com.sentinel.api;

import com.sentinel.repository.AlertRepository;
import com.sentinel.repository.MetricRepository;
import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import okhttp3.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class HealthEndpointTest {

    @Mock
    private MetricRepository metricRepository;
    
    @Mock
    private AlertRepository alertRepository;

    @Mock
    private com.sentinel.cache.MetricsCache metricsCache;

    @Test
    void testGetHealth() {
        MetricsController controller = new MetricsController(metricRepository, alertRepository, metricsCache);
        Javalin app = Javalin.create().get("/api/health", controller::getHealth);

        JavalinTest.test(app, (server, client) -> {
            Response response = client.get("/api/health");
            assertEquals(200, response.code());
            String body = response.body() != null ? response.body().string() : "";
            assertTrue(body.contains("\"status\":\"UP\""));
            assertTrue(body.contains("\"eventsIngested\""));
            assertTrue(body.contains("\"avgProcessingLatencyMs\""));
        });
    }
}
