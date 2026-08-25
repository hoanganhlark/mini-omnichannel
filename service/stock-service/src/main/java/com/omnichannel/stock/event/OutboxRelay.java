package com.omnichannel.stock.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnichannel.common.kafka.EventEnvelope;
import com.omnichannel.stock.entity.OutboxEvent;
import com.omnichannel.stock.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutionException;

@Component
public class OutboxRelay {

    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxRelay.class);
    private static final String SERVICE_NAME = "stock-service";
    private static final int MAX_ERROR_LENGTH = 2_000;

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, EventEnvelope> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final int batchSize;
    private final Duration retryDelay;

    public OutboxRelay(
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, EventEnvelope> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${app.outbox.batch-size:50}") int batchSize,
            @Value("${app.outbox.retry-delay:PT5S}") Duration retryDelay
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.batchSize = batchSize;
        this.retryDelay = retryDelay;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-delay:5000}")
    @Transactional
    public void publishPending() {
        publishBatch();
    }

    @Async
    @Transactional
    public void publishSoon() {
        publishBatch();
    }

    @Transactional
    public void publishBatch() {
        List<OutboxEvent> events = outboxEventRepository.findPublishableForUpdate(batchSize);
        for (OutboxEvent outboxEvent : events) {
            publish(outboxEvent);
        }
    }

    private void publish(OutboxEvent outboxEvent) {
        outboxEvent.markInProgress();
        try {
            EventEnvelope event = objectMapper.readValue(outboxEvent.getPayload(), EventEnvelope.class);
            kafkaTemplate.send(outboxEvent.getTopic(), outboxEvent.getMessageKey(), event).get();
            outboxEvent.markPublished();
            LOGGER.info(
                    "service={} operation=publish-outbox result=published correlationId={} eventId={} eventType={} attemptCount={}",
                    SERVICE_NAME,
                    outboxEvent.getCorrelationId(),
                    outboxEvent.getId(),
                    outboxEvent.getEventType(),
                    outboxEvent.getAttemptCount()
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            markFailed(outboxEvent, exception);
        } catch (ExecutionException | JsonProcessingException exception) {
            markFailed(outboxEvent, exception);
        }
    }

    private void markFailed(OutboxEvent outboxEvent, Exception exception) {
        outboxEvent.markFailed(truncate(exception.getMessage()), retryDelay);
        LOGGER.warn(
                "service={} operation=publish-outbox result=failed correlationId={} eventId={} eventType={} attemptCount={} exception={}",
                SERVICE_NAME,
                outboxEvent.getCorrelationId(),
                outboxEvent.getId(),
                outboxEvent.getEventType(),
                outboxEvent.getAttemptCount(),
                exception.getClass().getName()
        );
    }

    private String truncate(String value) {
        if (value == null || value.length() <= MAX_ERROR_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_ERROR_LENGTH);
    }
}
