package com.omnichannel.notification.config;

import java.util.UUID;

public final class CorrelationIdContext {

    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();

    private CorrelationIdContext() {
    }

    public static UUID getOrCreate() {
        UUID correlationId = CURRENT.get();
        if (correlationId == null) {
            correlationId = UUID.randomUUID();
            CURRENT.set(correlationId);
        }
        return correlationId;
    }

    public static void set(UUID correlationId) {
        CURRENT.set(correlationId);
    }

    public static void clear() {
        CURRENT.remove();
    }
}
