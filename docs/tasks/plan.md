# Plan

## Goal
Add Elasticsearch-backed order search support to `order-service` through a new endpoint in `OrderController`.

The feature should make it easy for back-office or support users to find orders by flexible search criteria such as order number, status, product code, creation date, total amount, and cancellation state.

## Current Behavior
`order-service` currently supports exact order lookup by order number through `GET /api/orders/{orderNumber}`.

Orders are stored in PostgreSQL using JPA entities. The current repository only exposes `findByOrderNumber`, which is appropriate for exact lookup but not for flexible search across order fields and nested order items.

Redis is already present in the project and is used by `stock-service` for frequently accessed stock quantity data. It is not a good fit for multi-field order search because Redis cache keys require known access patterns and do not provide rich filtering or search behavior by default.

## Target Behavior
`order-service` exposes a new search endpoint:

`GET /api/orders/search`

The endpoint supports searching and filtering by:

- `keyword`: partial match against `orderNumber` and product codes
- `status`: exact order status filter
- `productCode`: exact product code filter
- `createdFrom` and `createdTo`: order creation date range
- `minTotalAmount` and `maxTotalAmount`: order total amount range
- `cancellationRequested`: exact cancellation-requested filter
- `page` and `size`: pagination

PostgreSQL remains the source of truth for order writes and exact order lookup. Elasticsearch stores a denormalized order search document and is used only for search/read support.

When an order is created, confirmed, rejected, or cancelled, the corresponding Elasticsearch document is indexed or updated. If Elasticsearch is temporarily unavailable, the core order transaction should not be corrupted.

## Affected Files
- `docker-compose.yml`: Add a local Elasticsearch service for development.
- `service/order-service/pom.xml`: Add Spring Data Elasticsearch dependency.
- `service/order-service/src/main/resources/application.yml`: Add Elasticsearch connection configuration.
- `service/order-service/src/main/java/com/omnichannel/order/controller/OrderController.java`: Add `GET /api/orders/search` endpoint.
- `service/order-service/src/main/java/com/omnichannel/order/service/OrderService.java`: Trigger search-index updates after order state changes.
- `service/order-service/src/main/java/com/omnichannel/order/service/OrderSearchService.java`: New service for search queries and indexing operations.
- `service/order-service/src/main/java/com/omnichannel/order/document/OrderSearchDocument.java`: New Elasticsearch document model.
- `service/order-service/src/main/java/com/omnichannel/order/repository/OrderSearchRepository.java`: New Elasticsearch repository or custom search repository.
- `service/order-service/src/main/java/com/omnichannel/order/dto/OrderSearchRequest.java`: New request model for search filters.
- `service/order-service/src/main/java/com/omnichannel/order/dto/OrderSearchResponse.java`: New response model for search results.

## Open Questions
**Question 1: How should Elasticsearch stay synchronized with PostgreSQL?**
- **Options:**
  - A. Publish an application event from `OrderService` and index after the database transaction commits.
  - B. Publish order events and index asynchronously from a dedicated consumer.
- **Recommended:** Option A because this keeps the implementation inside `order-service` for now while still demonstrating a production-minded transaction boundary. A later separate search microservice can consume Kafka events and reuse the same document model.

**Question 2: What should happen if Elasticsearch indexing fails during order creation or status update?**
- **Options:**
  - A. Fail the whole API request.
  - B. Log the indexing error and allow the PostgreSQL transaction to remain the source of truth.
- **Recommended:** Option B because search is secondary infrastructure. Order creation and lifecycle transitions should not fail only because the search index is temporarily unavailable.

**Question 3: Should `/api/orders/search` return full `OrderResponse` objects or lighter search results?**
- **Options:**
  - A. Return full `OrderResponse` including all items.
  - B. Return `OrderSearchResponse` with searchable summary fields and product codes.
- **Recommended:** Option B because search results should be optimized for listing. The client can call `GET /api/orders/{orderNumber}` when it needs full order details.

**Question 4: Should existing orders be indexed automatically on startup?**
- **Options:**
  - A. Add a startup reindex job that copies all PostgreSQL orders into Elasticsearch.
  - B. Only index new and updated orders after the feature is deployed.
- **Recommended:** Option A for local/demo correctness, but keep it explicit and simple. In production, this would usually become an admin-triggered reindex job or batch process.

## Proposed Signatures (Pseudo-code)
```java
@GetMapping("/search")
ResponseEntity<Page<OrderSearchResponse>> search(OrderSearchRequest request) {
    return ResponseEntity.ok(orderSearchService.search(request));
}
```

```java
public record OrderSearchRequest(
        String keyword,
        OrderStatus status,
        String productCode,
        Instant createdFrom,
        Instant createdTo,
        BigDecimal minTotalAmount,
        BigDecimal maxTotalAmount,
        Boolean cancellationRequested,
        int page,
        int size
) {
}
```

```java
public record OrderSearchResponse(
        String orderNumber,
        OrderStatus status,
        BigDecimal totalAmount,
        boolean cancellationRequested,
        List<String> productCodes,
        Instant createdAt,
        Instant updatedAt
) {
}
```

```java
@Document(indexName = "orders")
public class OrderSearchDocument {
    @Id
    private String orderNumber;
    private OrderStatus status;
    private BigDecimal totalAmount;
    private boolean cancellationRequested;
    private List<String> productCodes;
    private Instant createdAt;
    private Instant updatedAt;

    static OrderSearchDocument from(Order order) {
        ...
    }
}
```

```java
public interface OrderSearchRepository extends ElasticsearchRepository<OrderSearchDocument, String> {
}
```

```java
@Service
public class OrderSearchService {
    Page<OrderSearchResponse> search(OrderSearchRequest request) {
        ...
    }

    void index(Order order) {
        ...
    }

    void reindexAllOrders() {
        ...
    }
}
```

## Recommended Approach
Use Elasticsearch as a denormalized read model for order search and keep PostgreSQL as the write model and source of truth.

The first implementation should publish an in-process application event from `OrderService` after successful persistence and state transitions. `OrderSearchSyncService` should handle that event after the PostgreSQL transaction commits and update Elasticsearch. This keeps the feature easy to understand, avoids a separate microservice for now, and prevents indexing data that later rolls back.

The search document should contain only fields needed for listing and filtering, especially `orderNumber`, `status`, `totalAmount`, `cancellationRequested`, `productCodes`, `createdAt`, and `updatedAt`.

The controller should expose search as a separate collection endpoint rather than overloading exact lookup. Exact lookup remains `GET /api/orders/{orderNumber}` and search becomes `GET /api/orders/search`.
