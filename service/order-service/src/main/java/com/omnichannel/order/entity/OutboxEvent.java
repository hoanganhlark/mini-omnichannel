package com.omnichannel.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_event")
public class OutboxEvent {

    protected OutboxEvent() {
    }

    public OutboxEvent(
            UUID id,
            String aggregateType,
            String aggregateId,
            String eventType,
            String topic,
            String messageKey,
            String payload,
            UUID correlationId
    ) {
        this.id = id;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.topic = topic;
        this.messageKey = messageKey;
        this.payload = payload;
        this.correlationId = correlationId;
        this.status = OutboxEventStatus.NEW;
        this.attemptCount = 0;
    }

    @Id
    @NotNull
    @Column(nullable = false, updatable = false)
    private UUID id;

    @NotBlank
    @Column(name = "aggregate_type", nullable = false, length = 128)
    private String aggregateType;

    @NotBlank
    @Column(name = "aggregate_id", nullable = false, length = 128)
    private String aggregateId;

    @NotBlank
    @Column(name = "event_type", nullable = false, length = 128)
    private String eventType;

    @NotBlank
    @Column(nullable = false)
    private String topic;

    @NotBlank
    @Column(name = "message_key", nullable = false)
    private String messageKey;

    @NotBlank
    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @NotNull
    @Column(name = "correlation_id", nullable = false)
    private UUID correlationId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OutboxEventStatus status;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "last_error", columnDefinition = "text")
    private String lastError;

    @PrePersist
    void beforeCreate() {
        Instant now = Instant.now();
        createdAt = now;
        if (nextAttemptAt == null) {
            nextAttemptAt = now;
        }
    }

    public UUID getId() {
        return id;
    }

    public String getEventType() {
        return eventType;
    }

    public String getTopic() {
        return topic;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getPayload() {
        return payload;
    }

    public UUID getCorrelationId() {
        return correlationId;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public void markInProgress() {
        status = OutboxEventStatus.IN_PROGRESS;
        attemptCount++;
        lastError = null;
    }

    public void markPublished() {
        status = OutboxEventStatus.PUBLISHED;
        publishedAt = Instant.now();
        lastError = null;
    }

    public void markFailed(String error, Duration retryDelay) {
        status = OutboxEventStatus.FAILED;
        lastError = error;
        nextAttemptAt = Instant.now().plus(retryDelay);
    }

    public void markPermanentlyFailed(String error) {
        status = OutboxEventStatus.PERMANENTLY_FAILED;
        lastError = error;
    }
}
