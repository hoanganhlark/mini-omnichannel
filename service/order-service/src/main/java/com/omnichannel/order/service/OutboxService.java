package com.omnichannel.order.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnichannel.order.entity.OutboxEvent;
import com.omnichannel.common.kafka.EventEnvelope;
import com.omnichannel.order.event.OutboxRelay;
import com.omnichannel.order.repository.OutboxEventRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Map;
import java.util.UUID;

@Service
public class OutboxService {

    private static final String AGGREGATE_TYPE_ORDER = "ORDER";

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<OutboxRelay> outboxRelay;

    public OutboxService(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            ObjectProvider<OutboxRelay> outboxRelay
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.outboxRelay = outboxRelay;
    }

    public void saveOrderEvent(
            String eventType,
            String orderNumber,
            UUID correlationId,
            Map<String, Object> payload,
            String topic
    ) {
        EventEnvelope event = EventEnvelope.create(eventType, orderNumber, correlationId, payload);
        OutboxEvent outboxEvent = new OutboxEvent(
                event.eventId(),
                AGGREGATE_TYPE_ORDER,
                orderNumber,
                eventType,
                topic,
                orderNumber,
                serialize(event),
                correlationId
        );
        outboxEventRepository.save(outboxEvent);
        triggerRelayAfterCommit();
    }

    private String serialize(EventEnvelope event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize outbox event " + event.eventId(), exception);
        }
    }

    private void triggerRelayAfterCommit() {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            outboxRelay.ifAvailable(OutboxRelay::publishSoon);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                outboxRelay.ifAvailable(OutboxRelay::publishSoon);
            }
        });
    }
}

