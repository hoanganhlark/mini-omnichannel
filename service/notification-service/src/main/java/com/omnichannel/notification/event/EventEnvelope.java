package com.omnichannel.notification.event;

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
}
