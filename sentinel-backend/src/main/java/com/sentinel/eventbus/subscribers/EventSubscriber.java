package com.sentinel.eventbus.subscribers;

import com.sentinel.model.Event;

/**
 * Interface for the Observer pattern.
 * Implementations subscribe to events from the EventBus.
 */
public interface EventSubscriber {
    void onEvent(Event event);
}
