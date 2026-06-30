package com.sentinel.api;

import com.sentinel.api.auth.JwtAuthMiddleware;
import com.sentinel.api.auth.JwtUtil;
import com.sentinel.api.exceptions.NotFoundException;
import com.sentinel.api.exceptions.UnauthorizedException;
import com.sentinel.api.exceptions.ValidationException;
import com.sentinel.model.MetricResult;
import com.sentinel.repository.AlertRepository;
import com.sentinel.repository.MetricRepository;
import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import okhttp3.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MetricsControllerTest {

    @Mock
    private MetricRepository metricRepository;
    
    @Mock
    private AlertRepository alertRepository;

    @Mock
    private com.sentinel.cache.MetricsCache metricsCache;

    private Javalin app;
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil("test-secret");
        MetricsController controller = new MetricsController(metricRepository, alertRepository, metricsCache);
        JwtAuthMiddleware authMiddleware = new JwtAuthMiddleware(jwtUtil);

        app = Javalin.create()
                .before("/api/metrics/*", authMiddleware)
                .get("/api/metrics/{repoName}", controller::getMetrics)
                .get("/api/metrics/{repoName}/dora", controller::getDoraMetrics)
                .exception(UnauthorizedException.class, (e, ctx) -> ctx.status(401).json("error"))
                .exception(ValidationException.class, (e, ctx) -> ctx.status(400).json("error"));
    }

    @Test
    void testGetMetricsUnauthenticated() {
        JavalinTest.test(app, (server, client) -> {
            Response response = client.get("/api/metrics/my-repo");
            assertEquals(401, response.code());
        });
    }

    @Test
    void testGetMetricsAuthenticatedButNoAccess() {
        JavalinTest.test(app, (server, client) -> {
            String token = jwtUtil.generateToken("u1", "a@a.com", Collections.singletonList("other-repo"));
            Response response = client.get("/api/metrics/my-repo", builder -> builder.header("Authorization", "Bearer " + token));
            assertEquals(401, response.code());
        });
    }

    @Test
    void testGetMetricsAuthenticatedWithAccess() {
        when(metricRepository.findByRepoAndMetric(eq("my-repo"), anyString()))
                .thenReturn(Collections.singletonList(new MetricResult("Metric", 1.0, "unit", "my-repo", Instant.now(), Instant.now(), Instant.now(), null)));

        JavalinTest.test(app, (server, client) -> {
            String token = jwtUtil.generateToken("u1", "a@a.com", Arrays.asList("my-repo"));
            Response response = client.get("/api/metrics/my-repo?window=LAST_7D", builder -> builder.header("Authorization", "Bearer " + token));
            assertEquals(200, response.code());
        });
    }
}
