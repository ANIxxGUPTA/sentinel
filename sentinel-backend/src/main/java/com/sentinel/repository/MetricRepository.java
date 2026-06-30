package com.sentinel.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.sentinel.model.MetricResult;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.sentinel.resilience.CircuitBreaker;

/**
 * Repository pattern implementation for the "metrics" collection in MongoDB.
 */
public class MetricRepository {

    private final MongoCollection<Document> collection;
    private final CircuitBreaker<Void> circuitBreaker = new CircuitBreaker<>("MetricRepository");

    public MetricRepository(MongoDatabase database) {
        this.collection = database.getCollection("metrics");
    }

    public void save(MetricResult result) {
        circuitBreaker.execute(() -> {
            Document doc = new Document("metricName", result.metricName())
                    .append("value", result.value())
                    .append("unit", result.unit())
                    .append("repoName", result.repoName())
                    .append("calculatedAt", result.calculatedAt().toEpochMilli())
                    .append("windowStart", result.windowStart().toEpochMilli())
                    .append("windowEnd", result.windowEnd().toEpochMilli())
                    .append("metadata", result.metadata());
            collection.insertOne(doc);
            return null;
        });
    }

    public MetricResult findLatestByRepo(String repoName) {
        Document doc = collection.find(Filters.eq("repoName", repoName))
                .sort(Sorts.descending("calculatedAt"))
                .first();
        if (doc == null) return null;
        return documentToMetricResult(doc);
    }

    public List<MetricResult> findByRepoAndMetric(String repoName, String metricName) {
        List<MetricResult> results = new ArrayList<>();
        collection.find(Filters.and(
                Filters.eq("repoName", repoName),
                Filters.eq("metricName", metricName)
        )).forEach(doc -> results.add(documentToMetricResult(doc)));
        return results;
    }

    private MetricResult documentToMetricResult(Document doc) {
        return new MetricResult(
                doc.getString("metricName"),
                doc.getDouble("value"),
                doc.getString("unit"),
                doc.getString("repoName"),
                Instant.ofEpochMilli(doc.getLong("calculatedAt")),
                Instant.ofEpochMilli(doc.getLong("windowStart")),
                Instant.ofEpochMilli(doc.getLong("windowEnd")),
                doc.getString("metadata")
        );
    }
}
