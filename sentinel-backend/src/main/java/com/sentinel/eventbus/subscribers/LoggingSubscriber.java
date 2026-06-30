package com.sentinel.eventbus.subscribers;

import com.sentinel.model.Event;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Subscriber that logs incoming events to SLF4J.
 */
public class LoggingSubscriber implements EventSubscriber {

    private static final Logger logger = LoggerFactory.getLogger(LoggingSubscriber.class);

    @Override
    public void onEvent(Event event) {
        logger.info("Received event - ID: {}, Type: {}, Repo: {}", event.eventId(), event.eventType(), event.repoName());
    }
}
