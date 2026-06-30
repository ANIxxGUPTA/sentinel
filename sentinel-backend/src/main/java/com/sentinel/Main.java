package com.sentinel;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.sentinel.api.GraphQLController;
import com.sentinel.api.MetricsController;
import com.sentinel.api.auth.AuthController;
import com.sentinel.api.auth.GitHubOAuthClient;
import com.sentinel.api.auth.JwtAuthMiddleware;
import com.sentinel.api.auth.JwtUtil;
import com.sentinel.api.exceptions.NotFoundException;
import com.sentinel.api.exceptions.UnauthorizedException;
import com.sentinel.api.exceptions.ValidationException;
import com.sentinel.observability.MetricsRegistry;
import com.sentinel.observability.TracingConfig;
import com.sentinel.repository.AlertRepository;
import com.sentinel.repository.MetricRepository;
import io.javalin.Javalin;
import io.javalin.plugin.bundled.CorsPluginConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

public class Main {

    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {
        TracingConfig.init();
        MetricsRegistry.startRedisPoller(
            System.getenv().getOrDefault("REDIS_HOST", "localhost"),
            Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379"))
        );

        String mongoUri = System.getenv().getOrDefault("MONGO_URI", "mongodb://localhost:27017/?maxPoolSize=20");
        if (!mongoUri.contains("maxPoolSize")) {
            mongoUri += (mongoUri.contains("?") ? "&" : "?") + "maxPoolSize=20";
        }
        MongoClient mongoClient = MongoClients.create(mongoUri);
        MongoDatabase database = mongoClient.getDatabase("sentinel");

        MetricRepository metricRepository = new MetricRepository(database);
        AlertRepository alertRepository = new AlertRepository(database);

        JwtUtil jwtUtil = new JwtUtil(System.getenv().getOrDefault("JWT_SECRET", "super-secret-key"));
        GitHubOAuthClient oAuthClient = new GitHubOAuthClient();
        AuthController authController = new AuthController(oAuthClient, jwtUtil);

        com.sentinel.cache.MetricsCache metricsCache = new com.sentinel.cache.MetricsCache(
            System.getenv().getOrDefault("REDIS_HOST", "localhost"),
            Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379"))
        );

        MetricsController metricsController = new MetricsController(metricRepository, alertRepository, metricsCache);
        GraphQLController graphQLController = new GraphQLController(metricRepository, alertRepository);

        JwtAuthMiddleware jwtAuthMiddleware = new JwtAuthMiddleware(jwtUtil);

        String frontendUrl = System.getenv().getOrDefault("FRONTEND_URL", "http://localhost:3000");

        Javalin app = Javalin.create(config -> {
            config.plugins.enableCors(cors -> {
                cors.add(it -> {
                    it.allowHost(frontendUrl);
                });
            });
        }).start(8080);

        // Global Exception Handlers
        app.exception(ValidationException.class, (e, ctx) -> {
            ctx.status(400).json("{\"error\":\"" + e.getMessage() + "\"}");
        });
        app.exception(UnauthorizedException.class, (e, ctx) -> {
            ctx.status(401).json("{\"error\":\"" + e.getMessage() + "\"}");
        });
        app.exception(NotFoundException.class, (e, ctx) -> {
            ctx.status(404).json("{\"error\":\"" + e.getMessage() + "\"}");
        });
        app.exception(Exception.class, (e, ctx) -> {
            String errorId = UUID.randomUUID().toString();
            logger.error("Unhandled Exception (ID: {})", errorId, e);
            ctx.status(500).json("{\"error\":\"Internal Server Error\", \"errorId\":\"" + errorId + "\"}");
        });

        // Middleware
        app.before("/api/metrics/*", jwtAuthMiddleware);
        app.before("/api/alerts/*", jwtAuthMiddleware);

        // Observability
        app.get("/metrics", ctx -> ctx.result(MetricsRegistry.registry.scrape()));

        app.after(ctx -> {
            long duration = (long) (ctx.req().getAttribute("javalin-request-duration-nanos") != null ? 
                (System.nanoTime() - (long) ctx.req().getAttribute("javalin-request-start-nanos")) : 0);
            MetricsRegistry.recordApiRequestDuration(ctx.method().name(), ctx.matchedPath(), ctx.statusCode(), duration);
        });
        app.before(ctx -> ctx.req().setAttribute("javalin-request-start-nanos", System.nanoTime()));

        // Routes
        app.post("/api/auth/github-callback", authController::githubCallback);
        app.get("/api/auth/device-login", authController::deviceLogin);
        app.get("/api/metrics/repos", metricsController::getRepos);
        app.get("/api/metrics/{repoName}", metricsController::getMetrics);
        app.get("/api/metrics/{repoName}/dora", metricsController::getDoraMetrics);
        app.get("/api/alerts/{repoName}", metricsController::getAlerts);
        app.post("/api/alerts/{alertId}/acknowledge", metricsController::acknowledgeAlert);
        app.get("/api/health", metricsController::getHealth);
        app.post("/api/graphql", graphQLController::handle);
        
        // Ensure graceful shutdown
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            app.stop();
            mongoClient.close();
        }));
    }
}
