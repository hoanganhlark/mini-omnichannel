# Plan

## Goal
Add a learning-focused resilience feature around order creation:

- Use one Feign call from order-service to stock-service to pre-check all order items before creating an order.
- Keep Kafka-based stock reservation as the source of truth after order creation.
- Add exponential backoff for order-service outbox publishing retries.
- Add a circuit breaker around outbound calls where failure should be handled explicitly.

## Current Behavior
Order creation saves a PENDING order, publishes an ORDER_CREATED outbox event, and relies on stock-service to reserve stock asynchronously. Stock-service then emits STOCK_RESERVED or STOCK_RESERVATION_FAILED, and order-service confirms or rejects the order from those events.

Order-service already has Kafka listener retry with exponential backoff through common-kafka. Order-service outbox publishing retries failed events with a fixed delay configured by app.outbox.retry-delay. No circuit breaker or Feign client is currently implemented.

## Target Behavior
When creating an order, order-service calls stock-service once with all requested items:

- If all items are available, create the PENDING order and publish ORDER_CREATED as today.
- If any item is missing or insufficient, reject the create-order request before saving the order.
- If the Feign stock check fails because stock-service is unavailable, times out, or the circuit is open, return a service-unavailable response in strict mode.

Outbox publishing failures should schedule the next attempt with exponential backoff based on attempt count, capped by configuration. Kafka listener retry should remain unchanged.

Circuit breaker behavior should be visible for the Feign stock availability call first. The outbox Kafka publisher can use the same Resilience4j dependency with a separate circuit breaker instance if implementation scope remains manageable.

## Affected Files
- `service/pom.xml`: Add dependency management for Spring Cloud/OpenFeign and Resilience4j if needed.
- `service/order-service/pom.xml`: Add OpenFeign and Resilience4j dependencies.
- `service/order-service/src/main/java/com/omnichannel/order/OrderApplication.java`: Enable Feign clients.
- `service/order-service/src/main/java/com/omnichannel/order/client/StockClient.java`: New Feign client for stock-service availability.
- `service/order-service/src/main/java/com/omnichannel/order/client/dto/*.java`: Local stock availability request/response DTO records.
- `service/order-service/src/main/java/com/omnichannel/order/service/StockAvailabilityService.java`: Convert order request items, call Feign, apply retry/circuit breaker policy, and throw order-facing exceptions.
- `service/order-service/src/main/java/com/omnichannel/order/service/OrderService.java`: Run stock pre-check before saving the order.
- `service/order-service/src/main/java/com/omnichannel/order/config/OutboxRetryProperties.java`: Bind exponential backoff settings.
- `service/order-service/src/main/java/com/omnichannel/order/event/OutboxRelay.java`: Calculate retry delay from attempt count and optionally wrap Kafka publish with circuit breaker.
- `service/order-service/src/main/java/com/omnichannel/order/entity/OutboxEvent.java`: Support permanently failed status or a non-publishable failed state if max attempts is reached.
- `service/order-service/src/main/java/com/omnichannel/order/exception/*.java`: Add exceptions and handler mapping for unavailable stock check and failed availability validation.
- `service/order-service/src/main/resources/application.yml`: Add stock-service URL, Feign timeout, Resilience4j, and outbox retry config.
- `service/stock-service/src/main/java/com/omnichannel/stock/controller/StockController.java`: Add batch availability endpoint.
- `service/stock-service/src/main/java/com/omnichannel/stock/dto/*.java`: Add stock availability request/response DTO records.
- `service/stock-service/src/main/java/com/omnichannel/stock/service/StockService.java`: Add read-only batch availability check.
- `service/order-service/src/test/java/...`: Add focused tests for create-order pre-check and retry-delay calculation if test setup allows.
- `service/stock-service/src/test/java/...`: Add focused tests for batch availability behavior if test setup allows.

## Open Questions
**Question 1: What should order-service do when stock-service is unavailable during the Feign pre-check?**
- **Options:**
  - A. Strict mode: return 503 and do not create the order.
  - B. Resilient mode: create the PENDING order and let Kafka reservation decide later.
- **Recommended:** Option A because the goal is to learn Feign retry and circuit breaker behavior, and strict mode makes failures explicit and easy to test.

**Question 2: Should stock availability pre-check reserve stock?**
- **Options:**
  - A. Check only; final reservation remains event-driven.
  - B. Synchronously reserve stock from order-service.
- **Recommended:** Option A because a check is read-only and avoids splitting the reservation authority across synchronous and asynchronous flows.

**Question 3: How should outbox max attempts be represented?**
- **Options:**
  - A. Add a new terminal status such as PERMANENTLY_FAILED.
  - B. Keep status FAILED but set next_attempt_at far in the future or stop selecting rows by attempt_count.
- **Recommended:** Option A because a terminal status is explicit and easier to monitor.

**Question 4: Where should circuit breaker be applied first?**
- **Options:**
  - A. Feign stock availability call only.
  - B. Feign stock availability call and Kafka outbox publish.
- **Recommended:** Option A first because it is the clearer learning target. Add the Kafka outbox circuit breaker as a second step after the Feign path works.

## Proposed Signatures (Pseudo-code)
```java
// stock-service dto
public record StockAvailabilityRequest(
        @NotEmpty List<StockAvailabilityItemRequest> items
) {}

public record StockAvailabilityItemRequest(
        @NotBlank String productCode,
        @NotNull @Positive Integer quantity
) {}

public record StockAvailabilityResponse(
        boolean available,
        List<StockAvailabilityItemResponse> items
) {}

public record StockAvailabilityItemResponse(
        String productCode,
        Integer requestedQuantity,
        Integer availableQuantity,
        boolean available,
        StockAvailabilityFailureReason reason
) {}

public enum StockAvailabilityFailureReason {
    PRODUCT_STOCK_NOT_FOUND,
    INSUFFICIENT_STOCK
}

// stock-service controller/service
@PostMapping("/availability")
ResponseEntity<StockAvailabilityResponse> checkAvailability(
        @Valid @RequestBody StockAvailabilityRequest request
);

@Transactional(readOnly = true)
public StockAvailabilityResponse checkAvailability(StockAvailabilityRequest request);

// order-service client
@FeignClient(name = "stock-service", url = "${app.clients.stock-service.url}")
public interface StockClient {
    @PostMapping("/api/stocks/availability")
    StockAvailabilityResponse checkAvailability(@RequestBody StockAvailabilityRequest request);
}

// order-service wrapper
public void assertAvailable(CreateOrderRequest request);

// outbox retry
@ConfigurationProperties(prefix = "app.outbox.retry")
public record OutboxRetryProperties(
        Duration initialInterval,
        double multiplier,
        Duration maxInterval,
        int maxAttempts
) {}

public Duration nextDelayForAttempt(int attemptCount);
```

## Recommended Approach
Keep this feature aligned with the existing service boundaries: order-service may pre-check stock through Feign for fast feedback, but stock-service remains responsible for final reservation through the existing Kafka flow. Implement the batch stock endpoint first, then the Feign client and strict-mode pre-check, then add Resilience4j retry/circuit breaker around that client. After that works, replace fixed outbox retry delay with exponential backoff and a terminal failure state.
