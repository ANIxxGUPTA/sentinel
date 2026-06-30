package com.sentinel.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import com.sentinel.model.Alert;
import com.sentinel.model.AlertSeverity;
import com.sentinel.resilience.CircuitBreaker;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class AlertRepository {

    private final MongoCollection<Document> collection;
    private final CircuitBreaker<Void> circuitBreaker = new CircuitBreaker<>("AlertRepository");

    public AlertRepository(MongoDatabase database) {
        this.collection = database.getCollection("alerts");
    }

    public void save(Alert alert) {
        circuitBreaker.execute(() -> {
            Document doc = new Document("alertId", alert.alertId())
                    .append("repoName", alert.repoName())
                    .append("ruleName", alert.ruleName())
                    .append("severity", alert.severity().name())
                    .append("message", alert.message())
                    .append("triggeredAt", alert.triggeredAt().toEpochMilli())
                    .append("status", alert.status());
            collection.insertOne(doc);
            return null;
        });
    }

    public List<Alert> findOpenAlertsByRepo(String repoName) {
        List<Alert> alerts = new ArrayList<>();
        collection.find(Filters.and(
                Filters.eq("repoName", repoName),
                Filters.eq("status", "OPEN")
        )).forEach(doc -> alerts.add(documentToAlert(doc)));
        return alerts;
    }

    public void acknowledge(String alertId) {
        circuitBreaker.execute(() -> {
            collection.updateOne(Filters.eq("alertId", alertId), Updates.set("status", "ACKNOWLEDGED"));
            return null;
        });
    }

    private Alert documentToAlert(Document doc) {
        return new Alert(
                doc.getString("alertId"),
                doc.getString("repoName"),
                doc.getString("ruleName"),
                AlertSeverity.valueOf(doc.getString("severity")),
                doc.getString("message"),
                Instant.ofEpochMilli(doc.getLong("triggeredAt")),
                doc.getString("status")
        );
    }
}
