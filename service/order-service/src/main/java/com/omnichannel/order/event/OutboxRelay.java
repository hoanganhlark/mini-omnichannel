package com.omnichannel.order.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnichannel.common.kafka.EventEnvelope;
import com.omnichannel.order.config.OutboxRetryProperties;
import com.omnichannel.order.entity.OutboxEvent;
import com.omnichannel.order.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
    private static final String SERVICE_NAME = "order-service";
    private static final int MAX_ERROR_LENGTH = 2_000;

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, EventEnvelope> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final int batchSize;
    private final OutboxRetryProperties retryProperties;

    public OutboxRelay(
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, EventEnvelope> kafkaTemplate,
            ObjectMapper objectMapper,
            OutboxRetryProperties retryProperties,
            org.springframework.core.env.Environment environment
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.retryProperties = retryProperties;
        this.batchSize = environment.getRequiredProperty("app.outbox.batch-size", Integer.class);
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-delay}")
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
        String error = truncate(exception.getMessage());
        if (outboxEvent.getAttemptCount() >= retryProperties.maxAttempts()) {
            outboxEvent.markPermanentlyFailed(error);
            LOGGER.error(
                    "service={} operation=publish-outbox result=permanently-failed correlationId={} eventId={} eventType={} attemptCount={} exception={}",
                    SERVICE_NAME,
                    outboxEvent.getCorrelationId(),
                    outboxEvent.getId(),
                    outboxEvent.getEventType(),
                    outboxEvent.getAttemptCount(),
                    exception.getClass().getName()
            );
            return;
        }

        outboxEvent.markFailed(error, nextDelayForAttempt(outboxEvent.getAttemptCount()));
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

    public Duration nextDelayForAttempt(int attemptCount) {
        double multiplier = Math.pow(retryProperties.multiplier(), Math.max(0, attemptCount - 1));
        long delayMillis = Math.round(retryProperties.initialInterval().toMillis() * multiplier);
        Duration delay = Duration.ofMillis(delayMillis);
        if (delay.compareTo(retryProperties.maxInterval()) > 0) {
            return retryProperties.maxInterval();
        }
        return delay;
    }

    private String truncate(String value) {
        if (value == null || value.length() <= MAX_ERROR_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_ERROR_LENGTH);
    }
}
