package com.sentinel.repository;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.sentinel.model.Event;
import org.bson.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.sentinel.resilience.CircuitBreaker;

/**
 * Repository pattern implementation for the "events" collection in MongoDB.
 */
public class EventRepository {

    private final MongoCollection<Document> collection;
    private final CircuitBreaker<Void> circuitBreaker = new CircuitBreaker<>("EventRepository");

    public EventRepository(MongoDatabase database) {
        this.collection = database.getCollection("events");
    }

    public void save(Event event) {
        circuitBreaker.execute(() -> {
            Document doc = new Document("eventId", event.eventId())
                    .append("sourceType", event.sourceType())
                    .append("eventType", event.eventType())
                    .append("repoName", event.repoName())
                    .append("authorEmail", event.authorEmail())
                    .append("timestamp", event.timestamp().toEpochMilli())
                    .append("rawPayload", event.rawPayload());
            collection.insertOne(doc);
            return null;
        });
    }

    public List<Event> findByRepoAndTimeRange(String repoName, Instant from, Instant to) {
        List<Event> events = new ArrayList<>();
        collection.find(Filters.and(
                Filters.eq("repoName", repoName),
                Filters.gte("timestamp", from.toEpochMilli()),
                Filters.lte("timestamp", to.toEpochMilli())
        )).forEach(doc -> events.add(documentToEvent(doc)));
        return events;
    }

    public List<Event> findByEventType(String type) {
        List<Event> events = new ArrayList<>();
        collection.find(Filters.eq("eventType", type))
                .forEach(doc -> events.add(documentToEvent(doc)));
        return events;
    }

    private Event documentToEvent(Document doc) {
        return new Event(
                doc.getString("eventId"),
                doc.getString("sourceType"),
                doc.getString("eventType"),
                doc.getString("repoName"),
                doc.getString("authorEmail"),
                Instant.ofEpochMilli(doc.getLong("timestamp")),
                doc.getString("rawPayload")
        );
    }
}
