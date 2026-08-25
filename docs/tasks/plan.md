# Plan

## Goal
Implement a transactional outbox pattern for Kafka-producing services so domain database changes and outbound events are persisted atomically. The goal is to prevent lost events when a service commits its database transaction but crashes before Kafka publish succeeds.

## Current Behavior
`order-service` and `stock-service` publish Kafka events directly through `KafkaTemplate`.

`order-service` currently uses `TransactionSynchronizationManager.afterCommit()` for `ORDER_CREATED` and `ORDER_CANCELLATION_REQUESTED`, which avoids publishing before commit, but the event itself is not durable. If Kafka publishing fails or the process crashes after commit, the event can be lost.

`stock-service` publishes result events from consumers after processing stock reservation or release. Its stock mutation and event publish are not atomic together.

Consumers already use `processed_event` tables for idempotent handling, which should remain in place because outbox publishing is still at-least-once.

## Target Behavior
When a service changes local state and needs to emit an event, it inserts an `outbox_event` row in the same database transaction as the domain change.

A background relay publishes pending outbox rows to Kafka and marks them as published. Multiple service instances can run the relay safely by claiming rows with PostgreSQL row locking.

The normal path should publish quickly by triggering relay processing after commit, while a scheduled job remains as a recovery fallback.

Expected guarantees:
- Domain state and outbound event record are committed atomically.
- Multiple service instances do not intentionally publish the same row concurrently.
- A crash after Kafka send but before marking the row as published can produce duplicates.
- Consumers continue deduplicating by stable `eventId` through `processed_event`.

## Affected Files
- `service/order-service/src/main/resources/db/migration/V3__create_outbox_event_table.sql`: Add `outbox_event` table and useful indexes.
- `service/stock-service/src/main/resources/db/migration/V3__create_outbox_event_table.sql`: Add equivalent stock service outbox table.
- `service/order-service/src/main/java/com/omnichannel/order/entity/OutboxEvent.java`: Add JPA entity for durable event rows.
- `service/stock-service/src/main/java/com/omnichannel/stock/entity/OutboxEvent.java`: Add equivalent entity.
- `service/order-service/src/main/java/com/omnichannel/order/entity/OutboxEventStatus.java`: Add `NEW`, `IN_PROGRESS`, `PUBLISHED`, `FAILED`.
- `service/stock-service/src/main/java/com/omnichannel/stock/entity/OutboxEventStatus.java`: Add equivalent enum.
- `service/order-service/src/main/java/com/omnichannel/order/repository/OutboxEventRepository.java`: Add query for retryable pending rows using `FOR UPDATE SKIP LOCKED`.
- `service/stock-service/src/main/java/com/omnichannel/stock/repository/OutboxEventRepository.java`: Add equivalent repository.
- `service/order-service/src/main/java/com/omnichannel/order/service/OutboxService.java`: Store order events transactionally and trigger relay after commit.
- `service/stock-service/src/main/java/com/omnichannel/stock/service/OutboxService.java`: Store stock events transactionally and trigger relay after commit.
- `service/order-service/src/main/java/com/omnichannel/order/event/OutboxRelay.java`: Publish order outbox events to Kafka and update status.
- `service/stock-service/src/main/java/com/omnichannel/stock/event/OutboxRelay.java`: Publish stock outbox events to Kafka and update status.
- `service/order-service/src/main/java/com/omnichannel/order/event/OrderEventPublisher.java`: Convert from direct Kafka publisher to outbox event creator, or replace usages with `OutboxService`.
- `service/stock-service/src/main/java/com/omnichannel/stock/event/StockEventPublisher.java`: Convert from direct Kafka publisher to outbox event creator, or replace usages with `OutboxService`.
- `service/order-service/src/main/java/com/omnichannel/order/service/OrderService.java`: Insert outbox rows inside create, confirm, reject, cancellation request, and cancellation completion transactions.
- `service/stock-service/src/main/java/com/omnichannel/stock/service/StockService.java`: Insert outbox rows inside reservation, reservation failure, and release transactions where applicable.
- `service/order-service/src/main/java/com/omnichannel/order/event/StockResultConsumer.java`: Ensure order status update and resulting outbox event are committed together.
- `service/stock-service/src/main/java/com/omnichannel/stock/event/OrderCreatedConsumer.java`: Ensure stock processing and resulting outbox event are committed together.
- `service/order-service/src/test/java/com/omnichannel/order/OrderApplicationTests.java`: Add focused persistence and relay behavior coverage if this remains the local test style.
- `service/stock-service/src/test/java/com/omnichannel/stock/StockApplicationTests.java`: Add equivalent stock coverage.

## Open Questions
**Question 1: How should low latency be handled?**
- **Options:**
  - A. Scheduled polling only with a short interval such as 500 ms or 1 second.
  - B. Insert outbox row transactionally, trigger an async relay after commit, and keep scheduled polling as fallback.
- **Recommended:** Option B because it keeps HTTP request latency low without making Kafka publishing part of the request success path.

**Question 2: How should multiple service instances claim outbox rows?**
- **Options:**
  - A. Use PostgreSQL `FOR UPDATE SKIP LOCKED` inside the relay transaction.
  - B. Add a distributed lock through Redis or another external coordinator.
- **Recommended:** Option A because PostgreSQL already owns the durable outbox state and this avoids extra infrastructure.

**Question 3: Should `eventId` be generated at publish time or outbox insert time?**
- **Options:**
  - A. Generate a new `eventId` every time the relay publishes.
  - B. Generate one stable `eventId` when inserting the outbox row and reuse it for every retry.
- **Recommended:** Option B because consumers need a stable id to deduplicate retried publishes.

**Question 4: Should `notification-service` also get an outbox now?**
- **Options:**
  - A. Add outbox to all services immediately.
  - B. Add outbox only to services that publish Kafka events today.
- **Recommended:** Option B because `notification-service` currently consumes events and stores notifications; it does not need outbox until it emits downstream events.

## Proposed Signatures (Pseudo-code)
```java
public enum OutboxEventStatus {
    NEW,
    IN_PROGRESS,
    PUBLISHED,
    FAILED
}
```

```java
public class OutboxEvent {
    private UUID id;
    private String aggregateType;
    private String aggregateId;
    private String eventType;
    private String topic;
    private String messageKey;
    private String payload;
    private UUID correlationId;
    private OutboxEventStatus status;
    private int attemptCount;
    private Instant nextAttemptAt;
    private Instant createdAt;
    private Instant publishedAt;
}
```

```java
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    @Query(value = """
            select *
            from outbox_event
            where status in ('NEW', 'FAILED')
              and next_attempt_at <= now()
            order by created_at
            limit :limit
            for update skip locked
            """, nativeQuery = true)
    List<OutboxEvent> findPublishableForUpdate(int limit);
}
```

```java
public class OutboxService {
    public void saveOrderEvent(String eventType, String orderNumber, UUID correlationId, Map<String, Object> payload);

    public void saveStockEvent(String eventType, String orderNumber, UUID correlationId, Map<String, Object> payload);

    private void triggerRelayAfterCommit();
}
```

```java
public class OutboxRelay {
    @Scheduled(fixedDelayString = "${app.outbox.poll-delay:5000}")
    public void publishPending();

    @Async
    public void publishSoon();

    @Transactional
    public void publishBatch();
}
```

## Recommended Approach
Use one local outbox implementation per publishing service instead of introducing a shared module. This matches the current project structure, where each service owns its own entities, repositories, Flyway migrations, Kafka configuration, and event envelope.

Keep the existing `EventEnvelope` wire format so current consumers do not need contract changes. The outbox row should store the serialized envelope payload and the Kafka topic/key. The outbox row id should be the envelope `eventId`.

Use PostgreSQL row locking for relay concurrency. This keeps multi-instance behavior predictable without Redis locks or leader election.

Use after-commit relay wake-up only as an optimization. Reliability must come from the scheduled relay polling durable `outbox_event` rows, not from the wake-up signal.
