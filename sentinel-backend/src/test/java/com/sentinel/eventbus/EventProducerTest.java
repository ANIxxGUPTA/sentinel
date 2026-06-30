package com.sentinel.eventbus;

import com.sentinel.model.Event;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.async.RedisAsyncCommands;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EventProducerTest {

    @Mock
    private StatefulRedisConnection<String, String> connection;

    @Mock
    private RedisAsyncCommands<String, String> asyncCommands;

    @Mock
    private io.lettuce.core.RedisFuture<String> redisFutureMock;

    @Test
    void testPublish() {
        when(connection.async()).thenReturn(asyncCommands);
        when(asyncCommands.xadd(eq("sentinel:events"), anyMap()))
                .thenReturn(redisFutureMock);

        EventProducer producer = new EventProducer(connection);
        Event event = new Event("id", "src", "type", "repo", "author", Instant.now(), "{}");

        producer.publish(event);

        ArgumentCaptor<Map<String, String>> mapCaptor = ArgumentCaptor.forClass(Map.class);
        verify(asyncCommands).xadd(eq("sentinel:events"), mapCaptor.capture());

        Map<String, String> payloadMap = mapCaptor.getValue();
        assertTrue(payloadMap.containsKey("payload"));
        assertTrue(payloadMap.get("payload").contains("\"eventId\":\"id\""));
    }
}
