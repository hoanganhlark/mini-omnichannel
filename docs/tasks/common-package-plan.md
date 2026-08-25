# Common Package Extraction Plan

## Goal
Introduce focused common modules for duplicated service infrastructure while preserving service ownership of domain logic, REST contracts, event types, and database schemas.

This plan is separate from the current outbox implementation plan in `docs/tasks/plan.md`. The current outbox plan should remain the implementation path for adding reliable event publishing first.

## Current Behavior
Each service is an independent Spring Boot application under `service/` with duplicated infrastructure code:

- Kafka listener retry and DLT configuration
- Correlation ID request filter and thread-local context
- Keycloak JWT role extraction
- OpenAPI bearer security setup
- Shared Kafka envelope shape
- Processed-event idempotency pattern in consumer services
- Mostly repeated Maven dependency declarations

The existing outbox plan intentionally keeps outbox code local in publishing services first so behavior can be stabilized before extracting shared infrastructure.

## Target Behavior
The repository should use small, purpose-specific common modules:

- `common-web`
- `common-security`
- `common-kafka`
- `common-outbox` or `common-kafka-outbox`
- optional `common-idempotency`

Services should depend only on the common modules they need. Common modules should contain infrastructure primitives and reusable adapters, not service business logic.

## Recommended Module Scope

### `service-parent`
Central Maven parent for all service modules.

Move here:
- Java version
- Spring Boot parent/version alignment
- dependency management
- plugin management
- shared test dependency versions

Keep local:
- service artifact IDs
- service-specific dependencies such as Redis
- service-specific application packaging

### `common-web`
Move here:
- `CorrelationIdFilter`
- `CorrelationIdContext`
- correlation ID constants such as `X-Correlation-Id` and MDC key
- shared API error response model
- validation error formatting helpers
- optional OpenAPI bearer auth helper

Keep local:
- controller classes
- controller DTOs
- service-specific exception mapping when behavior differs

### `common-security`
Move here:
- Keycloak realm/client role extraction
- reusable `Converter<Jwt, AbstractAuthenticationToken>`
- configurable client ID property for resource-access roles

Keep local:
- endpoint authorization rules
- role-to-route mapping
- service-specific public endpoint list if it differs

### `common-kafka`
Move here:
- shared `EventEnvelope` if the wire shape remains identical across services
- retry/backoff constants or properties
- common retryable Kafka/database exception registration
- DLT recoverer builder
- Kafka listener factory builder
- producer helper that injects event ID, timestamp, and correlation ID

Keep local:
- Kafka topic names when owned by a service
- domain event type enums such as `OrderEventType` and `StockEventType`
- payload DTOs and payload construction
- service-specific non-retryable exceptions, passed into the common builder

### `common-outbox`
Move here after the local outbox implementation is proven:
- outbox status enum
- mapped superclass or reusable embeddable fields for outbox rows
- relay claim/publish/retry algorithm
- retry status transitions
- Kafka publishing adapter
- cleanup policy
- relay properties

Keep local:
- Flyway migration files per service database
- concrete JPA entity if table ownership should remain explicit
- event creation decisions inside domain transactions
- aggregate type, aggregate ID, event type, topic, key, and payload mapping

### `common-idempotency`
Move here only if the processed-event flow becomes identical in multiple services:
- processed-event base shape
- helper for "process once" consumer execution
- duplicate-event handling utility

Keep local:
- concrete migration files
- concrete repository if service schemas need independent control

## Extraction Order
1. Add `service-parent` without changing runtime behavior.
2. Extract `common-web` correlation ID support.
3. Extract `common-security` JWT role conversion while keeping route authorization local.
4. Extract `common-kafka` envelope and Kafka retry/DLT builders.
5. Implement the current local outbox plan from `docs/tasks/plan.md`.
6. After outbox behavior is stable in `order-service` and `stock-service`, extract reusable relay and retry logic into `common-outbox`.
7. Consider `common-idempotency` only after the consumer idempotency pattern is clearly identical in at least two services.

## Open Questions
**Question 1: Should `common-outbox` be introduced before or after local outbox implementation?**
- **Options:**
  - A. Build shared outbox first.
  - B. Implement local outbox first, then extract common outbox infrastructure.
- **Recommended:** Option B because the repository does not yet have a working outbox implementation, and extracting after one complete implementation reduces premature abstraction.

**Question 2: Should event type enums move into `common-kafka`?**
- **Options:**
  - A. Move all event enums into common code.
  - B. Keep event enums local unless they become explicit cross-service contracts.
- **Recommended:** Option B because enums encode domain ownership and can create unnecessary compile-time coupling.

**Question 3: Should Redis move into common code now?**
- **Options:**
  - A. Create shared Redis cache abstractions immediately.
  - B. Keep Redis local until at least two services use the same cache pattern.
- **Recommended:** Option B because only `stock-service` currently has Redis-specific behavior.

## Proposed Structure
```text
service/
  pom.xml
  common-web/
  common-security/
  common-kafka/
  common-outbox/
  order-service/
  stock-service/
  notification-service/
```

## Implementation Notes
- Use Spring Boot auto-configuration only when the common module should be enabled by dependency presence.
- Prefer explicit service configuration for endpoint authorization and topic routing.
- Keep shared modules free of service package names such as `order`, `stock`, and `notification`.
- Make common components configurable through properties rather than constants where values may differ per service.
- Do not move business entities, REST DTOs, controllers, or service-specific exceptions into common modules.
