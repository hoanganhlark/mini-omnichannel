# Project Context (Agents Reference)

> Read-only context for Codex. Update only when project conventions change. Target length: 600 words or less.

## 1. Tech Stack Overview
- **Language & Version:** Java 21 across separate Maven Spring Boot services under `service/`.
- **Framework:** Spring Boot 4.1.1 with Web MVC, Validation, Actuator, Spring Data JPA, and Flyway.
- **Persistence/ORM:** PostgreSQL via Hibernate/JPA; Flyway migrations in each service's `src/main/resources/db/migration`; `ddl-auto: validate`.
- **Utility & Map Libraries:** No Lombok or MapStruct observed; mapping is done manually through DTO static factory methods.

## 2. Codebase Structure & Conventions
- **Architectural Pattern:** Simple Controller-Service-Repository per service; business rules live in service/domain entities, persistence behind Spring Data repositories.
- **Folder Conventions:** `controller`, `service`, `repository`, `entity`, `dto`, `exception` packages beneath each service root such as `com.omnichannel.order`.
- **Naming Conventions:** Controllers end with `Controller`; services end with `Service`; repositories end with `Repository`; request/response DTOs use names like `CreateOrderRequest`, `StockResponse`.

## 3. Implementation Rules
- **DTO Construction:** Existing DTOs are Java records with validation annotations on record components; responses commonly expose `static from(entity)` factories.
- **Mapping Strategy:** Manual mapping in service methods and response factories; avoid adding mapper frameworks unless the project adopts one broadly.
- **Validation:** Use Jakarta validation annotations on DTO/entity fields and `@Valid @RequestBody` in controllers.
- **Error & Exception Handling:** Service/domain code throws custom runtime exceptions; `@RestControllerAdvice` converts them to `ProblemDetail` with appropriate HTTP status.
- **Logging:** No logging convention observed yet; add logging only when useful for the requested behavior.
- **Transaction Scope:** Put transactions on service methods with `@Transactional`; use `readOnly = true` for queries.
- **Constants & Enums:** Domain states are enums in `entity` packages, e.g. `OrderStatus`, `NotificationType`.
- **Common Functionality:** Implement reusable cross-feature behavior in common packages instead of duplicating it inside feature packages.
- **Configuration Values:** Put feature configuration values in the appropriate `application.yml` file and bind/read them from configuration; avoid hard-coded config values in code.
- **Mini Omnichannel Progress:** Before continuing work from `docs/mini-omnichanel.md`, check `docs/mini-omnichanel-implementation-log.md` for the last implemented phase/ticket. After implementing a phase/ticket from that doc, update the log with only the latest implemented phase/ticket and goal so the next task knows where to continue.

## 4. Reusable Core Classes
- **Global Helpers:** No shared core module or helper package observed; keep utilities local unless repeated across services.
- **Base Classes:** No base entity or response wrapper; entities define their own id/audit fields and expose getters.
