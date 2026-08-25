package com.omnichannel.common.kafka;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record EventEnvelope(
        UUID eventId,
        String eventType,
        UUID correlationId,
        Instant occurredAt,
        String orderNumber,
        Map<String, Object> payload
) {

    public static EventEnvelope create(String eventType, String orderNumber, UUID correlationId, Map<String, Object> payload) {
        return new EventEnvelope(
                UUID.randomUUID(),
                eventType,
                correlationId,
                Instant.now(),
                orderNumber,
                payload
        );
    }
}
