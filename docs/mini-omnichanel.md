<a id="top"></a>

# Mini Omnichannel — Detailed Implementation Tickets

## Table of Contents

- [0. Project Goal](#0-project-goal)
- [1. System Scope](#1-system-scope)
- [2. Repository Structure](#2-repository-structure)
- [PHASE 1 — Basic Spring Boot Services](#phase-1-basic-spring-boot-services)
  - [TICKET 1.1 — Bootstrap Applications](#ticket-11-bootstrap-applications)
- [PHASE 2 — Stock Service](#phase-2-stock-service)
  - [TICKET 2.1 — Product Stock Entity](#ticket-21-product-stock-entity)
  - [TICKET 2.2 — Create Stock API](#ticket-22-create-stock-api)
  - [TICKET 2.3 — Get Stock API](#ticket-23-get-stock-api)
  - [TICKET 2.4 — Reserve Stock](#ticket-24-reserve-stock)
  - [TICKET 2.5 — Release Stock](#ticket-25-release-stock)
- [PHASE 3 — Order Service](#phase-3-order-service)
  - [TICKET 3.1 — Order Entities](#ticket-31-order-entities)
  - [TICKET 3.2 — Create Order](#ticket-32-create-order)
  - [TICKET 3.3 — Get Order](#ticket-33-get-order)
  - [TICKET 3.4 — Basic Order State Validation](#ticket-34-basic-order-state-validation)
- [PHASE 4 — Notification Service](#phase-4-notification-service)
  - [TICKET 4.1 — Notification Entity](#ticket-41-notification-entity)
  - [TICKET 4.2 — Notification Query API](#ticket-42-notification-query-api)
- [PHASE 5 — Database Migration](#phase-5-database-migration)
  - [TICKET 5.1 — Add Flyway](#ticket-51-add-flyway)
- [PHASE 6 — Local Infrastructure](#phase-6-local-infrastructure)
  - [TICKET 6.1 — PostgreSQL Docker](#ticket-61-postgresql-docker)
  - [TICKET 6.2 — Docker Compose Base Infrastructure](#ticket-62-docker-compose-base-infrastructure)
- [PHASE 7 — Kafka](#phase-7-kafka)
  - [TICKET 7.1 — Configure Kafka](#ticket-71-configure-kafka)
  - [TICKET 7.2 — Define Event Envelope](#ticket-72-define-event-envelope)
  - [TICKET 7.3 — OrderCreated Event](#ticket-73-ordercreated-event)
  - [TICKET 7.4 — Stock Consumer](#ticket-74-stock-consumer)
  - [TICKET 7.5 — StockReserved Event](#ticket-75-stockreserved-event)
  - [TICKET 7.6 — StockReservationFailed Event](#ticket-76-stockreservationfailed-event)
  - [TICKET 7.7 — Order Result Consumers](#ticket-77-order-result-consumers)
  - [TICKET 7.8 — Notification Consumer](#ticket-78-notification-consumer)
- [PHASE 8 — Kafka Topics](#phase-8-kafka-topics)
- [PHASE 9 — Partitioning](#phase-9-partitioning)
  - [TICKET 9.1 — Configure Multiple Partitions](#ticket-91-configure-multiple-partitions)
  - [TICKET 9.2 — Consumer Group Experiment](#ticket-92-consumer-group-experiment)
- [PHASE 10 — Idempotency](#phase-10-idempotency)
  - [TICKET 10.1 — Processed Events Table](#ticket-101-processed-events-table)
  - [TICKET 10.2 — Idempotent Stock Reservation](#ticket-102-idempotent-stock-reservation)
  - [TICKET 10.3 — Idempotent Notification](#ticket-103-idempotent-notification)
- [PHASE 11 — Kafka Retry](#phase-11-kafka-retry)
  - [TICKET 11.1 — Add Retry Policy](#ticket-111-add-retry-policy)
  - [TICKET 11.2 — Exception Classification](#ticket-112-exception-classification)
- [PHASE 12 — Dead Letter Topic](#phase-12-dead-letter-topic)
  - [TICKET 12.1 — DLT](#ticket-121-dlt)
  - [TICKET 12.2 — Manual DLT Test](#ticket-122-manual-dlt-test)
- [PHASE 13 — Cancellation Saga](#phase-13-cancellation-saga)
  - [TICKET 13.1 — Cancel Order API](#ticket-131-cancel-order-api)
  - [TICKET 13.2 — Release Stock](#ticket-132-release-stock)
  - [TICKET 13.3 — Complete Cancellation](#ticket-133-complete-cancellation)
  - [TICKET 13.4 — Cancellation Idempotency](#ticket-134-cancellation-idempotency)
- [PHASE 14 — Redis](#phase-14-redis)
  - [TICKET 14.1 — Add Redis](#ticket-141-add-redis)
  - [TICKET 14.2 — Cache Stock Query](#ticket-142-cache-stock-query)
  - [TICKET 14.3 — Cache Invalidation](#ticket-143-cache-invalidation)
- [PHASE 15 — Spring Security with Keycloak](#phase-15-spring-security)
  - [TICKET 15.1 — JWT Authentication](#ticket-151-jwt-authentication)
  - [TICKET 15.2 — Authorization](#ticket-152-authorization)
- [PHASE 16 — Observability](#phase-16-observability)
  - [TICKET 16.1 — Correlation ID](#ticket-161-correlation-id)
  - [TICKET 16.2 — Logging](#ticket-162-logging)
  - [TICKET 16.3 — Actuator](#ticket-163-actuator)
  - [TICKET 16.4 — Custom Metrics](#ticket-164-custom-metrics)
- [PHASE 17 — Unit Testing](#phase-17-unit-testing)
  - [TICKET 17.1 — Order Service Tests](#ticket-171-order-service-tests)
  - [TICKET 17.2 — Stock Service Tests](#ticket-172-stock-service-tests)
  - [TICKET 17.3 — Notification Tests](#ticket-173-notification-tests)
- [PHASE 18 — Integration Testing](#phase-18-integration-testing)
  - [TICKET 18.1 — PostgreSQL Testcontainer](#ticket-181-postgresql-testcontainer)
  - [TICKET 18.2 — Kafka Integration Test](#ticket-182-kafka-integration-test)
  - [TICKET 18.3 — Redis Integration Test](#ticket-183-redis-integration-test)
- [PHASE 19 — Dockerize Applications](#phase-19-dockerize-applications)
  - [TICKET 19.1 — Dockerfile](#ticket-191-dockerfile)
  - [TICKET 19.2 — Full Local Docker Compose](#ticket-192-full-local-docker-compose)
  - [TICKET 19.3 — Local End-to-End Test](#ticket-193-local-end-to-end-test)
- [PHASE 20 — Kubernetes Locally](#phase-20-kubernetes-locally)
  - [TICKET 20.1 — Kubernetes Manifests](#ticket-201-kubernetes-manifests)
  - [TICKET 20.2 — Health Probes](#ticket-202-health-probes)
  - [TICKET 20.3 — Resources](#ticket-203-resources)
- [PHASE 21 — Helm](#phase-21-helm)
  - [TICKET 21.1 — Create Application Helm Chart](#ticket-211-create-application-helm-chart)
  - [TICKET 21.2 — Environment Values](#ticket-212-environment-values)
- [PHASE 22 — AWS Terraform Foundation](#phase-22-aws-terraform-foundation)
  - [TICKET 22.1 — Terraform Bootstrap](#ticket-221-terraform-bootstrap)
  - [TICKET 22.2 — Terraform Variables](#ticket-222-terraform-variables)
- [PHASE 23 — AWS Networking](#phase-23-aws-networking)
  - [TICKET 23.1 — VPC](#ticket-231-vpc)
  - [TICKET 23.2 — Subnets](#ticket-232-subnets)
  - [TICKET 23.3 — Internet Gateway](#ticket-233-internet-gateway)
  - [TICKET 23.4 — NAT Strategy](#ticket-234-nat-strategy)
  - [TICKET 23.5 — Security Groups](#ticket-235-security-groups)
- [PHASE 24 — ECR](#phase-24-ecr)
  - [TICKET 24.1 — Create Repositories](#ticket-241-create-repositories)
  - [TICKET 24.2 — Push Images](#ticket-242-push-images)
- [PHASE 25 — EKS](#phase-25-eks)
  - [TICKET 25.1 — Create EKS Cluster](#ticket-251-create-eks-cluster)
  - [TICKET 25.2 — Worker Nodes](#ticket-252-worker-nodes)
  - [TICKET 25.3 — Configure kubectl](#ticket-253-configure-kubectl)
  - [TICKET 25.4 — Create Namespace](#ticket-254-create-namespace)
- [PHASE 26 — RDS PostgreSQL](#phase-26-rds-postgresql)
  - [TICKET 26.1 — Create RDS](#ticket-261-create-rds)
  - [TICKET 26.2 — Private Database](#ticket-262-private-database)
  - [TICKET 26.3 — Service Databases](#ticket-263-service-databases)
  - [TICKET 26.4 — Kubernetes DB Configuration](#ticket-264-kubernetes-db-configuration)
- [PHASE 27 — Amazon MSK](#phase-27-amazon-msk)
  - [TICKET 27.1 — Create MSK](#ticket-271-create-msk)
  - [TICKET 27.2 — Replace Local Kafka Configuration](#ticket-272-replace-local-kafka-configuration)
  - [TICKET 27.3 — Verify Kafka Flow in AWS](#ticket-273-verify-kafka-flow-in-aws)
- [PHASE 28 — ElastiCache](#phase-28-elasticache)
  - [TICKET 28.1 — Create Redis](#ticket-281-create-redis)
  - [TICKET 28.2 — Replace Local Redis Configuration](#ticket-282-replace-local-redis-configuration)
- [PHASE 29 — Deploy Applications to EKS](#phase-29-deploy-applications-to-eks)
  - [TICKET 29.1 — Order Service Deployment](#ticket-291-order-service-deployment)
  - [TICKET 29.2 — Stock Service Deployment](#ticket-292-stock-service-deployment)
  - [TICKET 29.3 — Notification Service Deployment](#ticket-293-notification-service-deployment)
- [PHASE 30 — AWS External Access](#phase-30-aws-external-access)
  - [TICKET 30.1 — Kubernetes Ingress / AWS Load Balancer](#ticket-301-kubernetes-ingress-aws-load-balancer)
  - [TICKET 30.2 — Test Public Endpoint](#ticket-302-test-public-endpoint)
- [PHASE 31 — CloudWatch](#phase-31-cloudwatch)
  - [TICKET 31.1 — Container Logs](#ticket-311-container-logs)
  - [TICKET 31.2 — Troubleshooting Exercise](#ticket-312-troubleshooting-exercise)
- [PHASE 32 — AWS End-to-End Scenario](#phase-32-aws-end-to-end-scenario)
  - [TICKET 32.1 — Successful Order](#ticket-321-successful-order)
  - [TICKET 32.2 — Failed Order](#ticket-322-failed-order)
  - [TICKET 32.3 — Duplicate Event](#ticket-323-duplicate-event)
  - [TICKET 32.4 — Retry / DLT](#ticket-324-retry-dlt)
- [PHASE 33 — Destroy AWS Environment](#phase-33-destroy-aws-environment)
  - [TICKET 33.1 — Destroy](#ticket-331-destroy)
- [PHASE 34 — Camunda 8 Local](#phase-34-camunda-8-local)
  - [TICKET 34.1 — Run Camunda Locally](#ticket-341-run-camunda-locally)
  - [TICKET 34.2 — Create BPMN](#ticket-342-create-bpmn)
- [PHASE 35 — Camunda Workers](#phase-35-camunda-workers)
  - [TICKET 35.1 — Reserve Stock Worker](#ticket-351-reserve-stock-worker)
  - [TICKET 35.2 — Confirm Order Worker](#ticket-352-confirm-order-worker)
  - [TICKET 35.3 — Reject Order Worker](#ticket-353-reject-order-worker)
  - [TICKET 35.4 — Notification Worker](#ticket-354-notification-worker)
- [PHASE 36 — Camunda Retry](#phase-36-camunda-retry)
  - [TICKET 36.1 — Simulated Technical Failure](#ticket-361-simulated-technical-failure)
  - [TICKET 36.2 — Incident](#ticket-362-incident)
- [PHASE 37 — Compensation](#phase-37-compensation)
  - [TICKET 37.1 — Compensation Scenario](#ticket-371-compensation-scenario)
  - [TICKET 37.2 — Idempotent Compensation](#ticket-372-idempotent-compensation)
- [PHASE 38 — Optional Camunda on AWS](#phase-38-optional-camunda-on-aws)
  - [TICKET 38.1 — Camunda Helm Deployment](#ticket-381-camunda-helm-deployment)
  - [TICKET 38.2 — Connect Spring Boot Workers](#ticket-382-connect-spring-boot-workers)
- [PHASE 39 — Interview Review](#phase-39-interview-review)
  - [TICKET 39.1 — Explain Order Flow](#ticket-391-explain-order-flow)
  - [TICKET 39.2 — Explain Kafka](#ticket-392-explain-kafka)
  - [TICKET 39.3 — Explain Transactions](#ticket-393-explain-transactions)
  - [TICKET 39.4 — Explain Redis](#ticket-394-explain-redis)
  - [TICKET 39.5 — Explain Kubernetes](#ticket-395-explain-kubernetes)
  - [TICKET 39.6 — Explain AWS Architecture](#ticket-396-explain-aws-architecture)
  - [TICKET 39.7 — Explain Camunda Migration](#ticket-397-explain-camunda-migration)
- [Final Definition of Done](#final-definition-of-done)
- [Scope Guardrails](#scope-guardrails)
- [Recommended Fast Implementation Order](#recommended-fast-implementation-order)
  - [Priority Levels](#priority-levels)


[Back to top](#top)

<a id="0-project-goal"></a>

## 0. Project Goal

Build a small omnichannel backend that is simple enough to implement quickly but broad enough to review:

* Java 21
* Spring Boot
* REST API
* Validation
* Exception handling
* JPA / Hibernate
* PostgreSQL
* Transactions
* Kafka
* Consumer groups
* Partitioning
* Retry / exponential backoff
* DLT
* Idempotency
* Redis
* Cache-aside
* JWT / Spring Security
* JUnit / Mockito
* Testcontainers
* Docker
* Docker Compose
* Kubernetes
* Helm
* AWS EKS
* ECR
* RDS
* MSK
* ElastiCache
* CloudWatch
* Terraform
* Camunda 8
* Saga / compensation

The objective is **review and hands-on practice**, not production completeness.

---

[Back to top](#top)

<a id="1-system-scope"></a>

# 1. System Scope

Implement exactly three services:

```text
order-service
stock-service
notification-service
```

Main business flow:

```text
Create Order
    ↓
Reserve Stock
    ↓
Confirm Order
    ↓
Notify Customer
```

Failure flow:

```text
Create Order
    ↓
Reserve Stock
    ↓
Insufficient Stock
    ↓
Reject Order
    ↓
Notify Customer
```

Cancellation flow:

```text
Cancel Confirmed Order
    ↓
Release Stock
    ↓
Mark Order Cancelled
    ↓
Notify Customer
```

---

[Back to top](#top)

<a id="2-repository-structure"></a>

# 2. Repository Structure

Use one repository:

```text
mini-omnichannel/
│
├── order-service/
├── stock-service/
├── notification-service/
│
├── infra/
│   ├── docker/
│   ├── kubernetes/
│   ├── helm/
│   └── terraform/
│
├── docker-compose.yml
└── README.md
```

Each Spring Boot service should roughly contain:

```text
src/main/java/.../
├── controller/
├── service/
├── repository/
├── entity/
├── dto/
├── event/
├── exception/
├── config/
└── security/
```

Do not create excessive abstraction.

---

[Back to top](#top)

<a id="phase-1-basic-spring-boot-services"></a>

# PHASE 1 — Basic Spring Boot Services

Goal:

> Get all three services running with PostgreSQL and REST before Kafka.

---

[Back to top](#top)

<a id="ticket-11-bootstrap-applications"></a>

## TICKET 1.1 — Bootstrap Applications

### Goal

Create three Spring Boot applications.

### Services

```text
order-service
stock-service
notification-service
```

### Java

```text
Java 21
```

### Recommended dependencies

All:

```text
spring-boot-starter-web
spring-boot-starter-validation
spring-boot-starter-actuator
spring-boot-starter-test
```

Database services:

```text
spring-boot-starter-data-jpa
postgresql
flyway
```

Later phases will add:

```text
spring-kafka
spring-data-redis
spring-security
```

### Configuration

Use:

```text
application.yml
application-local.yml
application-aws.yml
```

Do not hardcode environment-specific hostnames.

### Acceptance Criteria

Every service starts successfully.

Every service exposes:

```text
GET /actuator/health
```

Expected:

```json
{
  "status": "UP"
}
```

---

[Back to top](#top)

<a id="phase-2-stock-service"></a>

# PHASE 2 — Stock Service

---

[Back to top](#top)

<a id="ticket-21-product-stock-entity"></a>

## TICKET 2.1 — Product Stock Entity

### Goal

Store available stock.

### Entity

```text
ProductStock
```

Fields:

```text
id                Long
productCode       String
productName       String
availableQuantity Integer
createdAt         Instant
updatedAt         Instant
```

### Constraints

```text
productCode unique
productCode not null
productName not null
availableQuantity >= 0
```

### Database Table

```text
product_stock
```

### Index

Unique index:

```text
product_code
```

### Acceptance Criteria

Application starts and Flyway creates the table.

---

[Back to top](#top)

<a id="ticket-22-create-stock-api"></a>

## TICKET 2.2 — Create Stock API

### Endpoint

```text
POST /api/stocks
```

Request:

```json
{
  "productCode": "IPHONE-15",
  "productName": "iPhone 15",
  "quantity": 100
}
```

Response:

```json
{
  "productCode": "IPHONE-15",
  "productName": "iPhone 15",
  "availableQuantity": 100
}
```

### Validation

Reject:

```text
empty productCode
empty productName
negative quantity
duplicate productCode
```

### HTTP Status

Success:

```text
201 Created
```

Validation:

```text
400 Bad Request
```

Duplicate:

```text
409 Conflict
```

---

[Back to top](#top)

<a id="ticket-23-get-stock-api"></a>

## TICKET 2.3 — Get Stock API

### Endpoint

```text
GET /api/stocks/{productCode}
```

Example:

```text
GET /api/stocks/IPHONE-15
```

### Response

```json
{
  "productCode": "IPHONE-15",
  "productName": "iPhone 15",
  "availableQuantity": 100
}
```

Missing product:

```text
404 Not Found
```

---

[Back to top](#top)

<a id="ticket-24-reserve-stock"></a>

## TICKET 2.4 — Reserve Stock

### Endpoint

Temporary REST endpoint for Phase 1:

```text
POST /api/stocks/{productCode}/reserve
```

Request:

```json
{
  "quantity": 2
}
```

### Business Logic

Validate:

```text
quantity > 0
```

Then:

```text
availableQuantity >= quantity
```

If true:

```text
availableQuantity =
availableQuantity - quantity
```

Otherwise:

```text
throw InsufficientStockException
```

### Transaction

Reservation must execute inside a database transaction.

### Acceptance Criteria

Given:

```text
stock = 10
reserve = 3
```

Result:

```text
stock = 7
```

Given:

```text
stock = 2
reserve = 3
```

Result:

```text
reservation fails
stock remains 2
```

---

[Back to top](#top)

<a id="ticket-25-release-stock"></a>

## TICKET 2.5 — Release Stock

### Endpoint

```text
POST /api/stocks/{productCode}/release
```

Request:

```json
{
  "quantity": 2
}
```

Behavior:

```text
availableQuantity += quantity
```

Reject:

```text
quantity <= 0
```

---

[Back to top](#top)

<a id="phase-3-order-service"></a>

# PHASE 3 — Order Service

---

[Back to top](#top)

<a id="ticket-31-order-entities"></a>

## TICKET 3.1 — Order Entities

Create:

```text
Order
OrderItem
```

### Order

Fields:

```text
id
orderNumber
status
totalAmount
createdAt
updatedAt
```

Status:

```text
PENDING
CONFIRMED
REJECTED
CANCELLED
```

### OrderItem

Fields:

```text
id
orderId
productCode
quantity
unitPrice
```

### Relationship

```text
Order 1 ---- * OrderItem
```

Use:

```text
@OneToMany
@ManyToOne
```

Prefer lazy loading where appropriate.

### Constraints

```text
orderNumber unique
quantity > 0
unitPrice >= 0
```

---

[Back to top](#top)

<a id="ticket-32-create-order"></a>

## TICKET 3.2 — Create Order

### Endpoint

```text
POST /api/orders
```

Request:

```json
{
  "items": [
    {
      "productCode": "IPHONE-15",
      "quantity": 2,
      "unitPrice": 800
    },
    {
      "productCode": "AIRPODS",
      "quantity": 1,
      "unitPrice": 200
    }
  ]
}
```

### Backend Calculates Total

```text
total =
sum(quantity × unitPrice)
```

Do not accept total from client.

### Initial Status

```text
PENDING
```

### Generate

```text
orderNumber
```

Simple implementation is sufficient.

Example:

```text
ORD-{UUID}
```

### Acceptance Criteria

Order and items persist within one transaction.

---

[Back to top](#top)

<a id="ticket-33-get-order"></a>

## TICKET 3.3 — Get Order

### Endpoint

```text
GET /api/orders/{orderNumber}
```

Return:

```text
orderNumber
status
totalAmount
items
createdAt
```

Missing:

```text
404
```

---

[Back to top](#top)

<a id="ticket-34-basic-order-state-validation"></a>

## TICKET 3.4 — Basic Order State Validation

Implement allowed transitions:

```text
PENDING → CONFIRMED
PENDING → REJECTED
CONFIRMED → CANCELLED
```

Disallow:

```text
REJECTED → CONFIRMED
CANCELLED → CONFIRMED
CANCELLED → CANCELLED
```

Keep the implementation simple.

---

[Back to top](#top)

<a id="phase-4-notification-service"></a>

# PHASE 4 — Notification Service

---

[Back to top](#top)

<a id="ticket-41-notification-entity"></a>

## TICKET 4.1 — Notification Entity

Fields:

```text
id
orderNumber
type
status
message
createdAt
```

Type:

```text
ORDER_CONFIRMED
ORDER_REJECTED
ORDER_CANCELLED
```

Status:

```text
SENT
FAILED
```

No real email integration.

Treat database insertion as successful sending.

---

[Back to top](#top)

<a id="ticket-42-notification-query-api"></a>

## TICKET 4.2 — Notification Query API

Endpoints:

```text
GET /api/notifications
GET /api/notifications/order/{orderNumber}
```

Purpose:

Debugging and demonstration.

---

[Back to top](#top)

<a id="phase-5-database-migration"></a>

# PHASE 5 — Database Migration

---

[Back to top](#top)

<a id="ticket-51-add-flyway"></a>

## TICKET 5.1 — Add Flyway

Each service owns its migrations.

Example:

```text
src/main/resources/db/migration/

V1__create_order_tables.sql
```

Stock:

```text
V1__create_stock_table.sql
```

Notification:

```text
V1__create_notification_table.sql
```

Set Hibernate:

```yaml
ddl-auto: validate
```

### Goal

Understand:

```text
Hibernate schema validation
vs
database migration
```

---

[Back to top](#top)

<a id="phase-6-local-infrastructure"></a>

# PHASE 6 — Local Infrastructure

---

[Back to top](#top)

<a id="ticket-61-postgresql-docker"></a>

## TICKET 6.1 — PostgreSQL Docker

Run one PostgreSQL container locally.

Create logically separated databases:

```text
sc-order
sc-stock
sc-notification
```

All services may share one PostgreSQL server.

Do not create three PostgreSQL containers.

---

[Back to top](#top)

<a id="ticket-62-docker-compose-base-infrastructure"></a>

## TICKET 6.2 — Docker Compose Base Infrastructure

Add:

```text
PostgreSQL
Kafka
Redis
```

Initially services may still run from IDE.

Expected:

```bash
docker compose up -d
```

Starts infrastructure.

---

[Back to top](#top)

<a id="phase-7-kafka"></a>

# PHASE 7 — Kafka

Goal:

> Convert the order workflow from REST coordination to asynchronous events.

---

[Back to top](#top)

<a id="ticket-71-configure-kafka"></a>

## TICKET 7.1 — Configure Kafka

Add:

```text
spring-kafka
```

Configure bootstrap server externally:

```text
KAFKA_BOOTSTRAP_SERVERS
```

Local:

```text
localhost:9092
```

AWS later:

```text
MSK bootstrap servers
```

Do not change source code between environments.

---

[Back to top](#top)

<a id="ticket-72-define-event-envelope"></a>

## TICKET 7.2 — Define Event Envelope

All events should include:

```text
eventId
eventType
correlationId
occurredAt
orderNumber
payload
```

Example conceptual event:

```json
{
  "eventId": "uuid",
  "eventType": "ORDER_CREATED",
  "correlationId": "uuid",
  "occurredAt": "...",
  "orderNumber": "ORD-123",
  "payload": {}
}
```

Do not create an overly generic framework.

Simple Java records/classes are enough.

---

[Back to top](#top)

<a id="ticket-73-ordercreated-event"></a>

## TICKET 7.3 — OrderCreated Event

After creating an order:

```text
save order
↓
publish ORDER_CREATED
```

Event payload:

```text
orderNumber
items
```

Each item:

```text
productCode
quantity
```

Kafka key:

```text
orderNumber
```

### Acceptance Criteria

Creating one order produces one event.

---

[Back to top](#top)

<a id="ticket-74-stock-consumer"></a>

## TICKET 7.4 — Stock Consumer

Stock service listens to:

```text
ORDER_CREATED
```

Flow:

```text
consume event
↓
validate stock for every item
↓
reserve all items
```

### Atomic Rule

If any product has insufficient stock:

```text
reserve nothing
```

Use one local DB transaction.

---

[Back to top](#top)

<a id="ticket-75-stockreserved-event"></a>

## TICKET 7.5 — StockReserved Event

On successful reservation:

Publish:

```text
STOCK_RESERVED
```

Fields:

```text
eventId
orderNumber
correlationId
```

---

[Back to top](#top)

<a id="ticket-76-stockreservationfailed-event"></a>

## TICKET 7.6 — StockReservationFailed Event

On insufficient stock:

Publish:

```text
STOCK_RESERVATION_FAILED
```

Payload:

```text
orderNumber
reason
```

Example:

```text
INSUFFICIENT_STOCK
```

---

[Back to top](#top)

<a id="ticket-77-order-result-consumers"></a>

## TICKET 7.7 — Order Result Consumers

Order service consumes:

```text
STOCK_RESERVED
STOCK_RESERVATION_FAILED
```

Behavior:

```text
STOCK_RESERVED
→ PENDING → CONFIRMED

STOCK_RESERVATION_FAILED
→ PENDING → REJECTED
```

Publish afterward:

```text
ORDER_CONFIRMED
ORDER_REJECTED
```

---

[Back to top](#top)

<a id="ticket-78-notification-consumer"></a>

## TICKET 7.8 — Notification Consumer

Notification service consumes:

```text
ORDER_CONFIRMED
ORDER_REJECTED
```

Create corresponding notification record.

---

[Back to top](#top)

<a id="phase-8-kafka-topics"></a>

# PHASE 8 — Kafka Topics

Keep topic count manageable.

Use:

```text
order-events
stock-events
notification-events
```

Instead of one topic for every event.

Example:

```text
order-events
  ORDER_CREATED
  ORDER_CONFIRMED
  ORDER_REJECTED
  ORDER_CANCELLED

stock-events
  STOCK_RESERVED
  STOCK_RESERVATION_FAILED
  STOCK_RELEASED
```

Consumer determines event type.

### Goal

Practice:

```text
topic design
event type
consumer group
```

without creating 20 topics.

---

[Back to top](#top)

<a id="phase-9-partitioning"></a>

# PHASE 9 — Partitioning

---

[Back to top](#top)

<a id="ticket-91-configure-multiple-partitions"></a>

## TICKET 9.1 — Configure Multiple Partitions

Use:

```text
3 partitions
```

for order-related topics.

Kafka key:

```text
orderNumber
```

Verify:

```text
same orderNumber
→ same partition
```

### Understand

Kafka guarantees ordering:

```text
within one partition
```

Not globally.

---

[Back to top](#top)

<a id="ticket-92-consumer-group-experiment"></a>

## TICKET 9.2 — Consumer Group Experiment

Run two stock-service instances.

Example:

```text
stock-service instance 1
stock-service instance 2
```

Use same:

```text
group-id
```

Observe partition assignment.

No special feature implementation required.

---

[Back to top](#top)

<a id="phase-10-idempotency"></a>

# PHASE 10 — Idempotency

This phase is important.

---

[Back to top](#top)

<a id="ticket-101-processed-events-table"></a>

## TICKET 10.1 — Processed Events Table

Each consuming service creates:

```text
processed_event
```

Fields:

```text
event_id
event_type
processed_at
```

Primary or unique key:

```text
event_id
```

---

[Back to top](#top)

<a id="ticket-102-idempotent-stock-reservation"></a>

## TICKET 10.2 — Idempotent Stock Reservation

Before reservation:

```text
event exists?
    yes → skip
    no  → continue
```

After successful processing:

```text
save processed event
```

Business update and processed-event record should preferably participate in the same DB transaction.

### Test

Publish identical:

```text
ORDER_CREATED eventId=abc
```

twice.

Expected:

```text
stock changes once
```

---

[Back to top](#top)

<a id="ticket-103-idempotent-notification"></a>

## TICKET 10.3 — Idempotent Notification

Duplicate:

```text
ORDER_CONFIRMED
```

must not produce duplicate notification records.

---

[Back to top](#top)

<a id="phase-11-kafka-retry"></a>

# PHASE 11 — Kafka Retry

---

[Back to top](#top)

<a id="ticket-111-add-retry-policy"></a>

## TICKET 11.1 — Add Retry Policy

Use Spring Kafka retry support.

Retry temporary exceptions.

Example:

```text
1 second
2 seconds
4 seconds
```

Maximum:

```text
3 retries
```

Use exponential backoff.

---

[Back to top](#top)

<a id="ticket-112-exception-classification"></a>

## TICKET 11.2 — Exception Classification

Retry:

```text
database temporarily unavailable
network timeout
temporary dependency failure
```

Do not retry:

```text
invalid payload
unsupported event type
invalid business state
```

You may simulate failures for practice.

---

[Back to top](#top)

<a id="phase-12-dead-letter-topic"></a>

# PHASE 12 — Dead Letter Topic

---

[Back to top](#top)

<a id="ticket-121-dlt"></a>

## TICKET 12.1 — DLT

When retry is exhausted:

```text
original event
→ dead-letter topic
```

Example:

```text
stock-events.DLT
```

Log:

```text
eventId
orderNumber
correlationId
exception
retry count
```

---

[Back to top](#top)

<a id="ticket-122-manual-dlt-test"></a>

## TICKET 12.2 — Manual DLT Test

Create a temporary failure flag.

Example property:

```text
app.simulate-stock-failure=true
```

Trigger an order.

Verify:

```text
retry
retry
retry
DLT
```

Then disable the simulation.

Do not build a DLT management UI.

---

[Back to top](#top)

<a id="phase-13-cancellation-saga"></a>

# PHASE 13 — Cancellation Saga

---

[Back to top](#top)

<a id="ticket-131-cancel-order-api"></a>

## TICKET 13.1 — Cancel Order API

Endpoint:

```text
POST /api/orders/{orderNumber}/cancel
```

Allowed only when:

```text
status = CONFIRMED
```

Initially publish:

```text
ORDER_CANCELLATION_REQUESTED
```

Do not mark the order cancelled immediately.

---

[Back to top](#top)

<a id="ticket-132-release-stock"></a>

## TICKET 13.2 — Release Stock

Stock service consumes:

```text
ORDER_CANCELLATION_REQUESTED
```

Release quantities.

Publish:

```text
STOCK_RELEASED
```

---

[Back to top](#top)

<a id="ticket-133-complete-cancellation"></a>

## TICKET 13.3 — Complete Cancellation

Order service consumes:

```text
STOCK_RELEASED
```

Update:

```text
CONFIRMED → CANCELLED
```

Publish:

```text
ORDER_CANCELLED
```

Notification service handles event.

---

[Back to top](#top)

<a id="ticket-134-cancellation-idempotency"></a>

## TICKET 13.4 — Cancellation Idempotency

Sending cancellation twice must not:

```text
release stock twice
```

Expected second behavior:

```text
ignore
or
return current state
```

---

[Back to top](#top)

<a id="phase-14-redis"></a>

# PHASE 14 — Redis

---

[Back to top](#top)

<a id="ticket-141-add-redis"></a>

## TICKET 14.1 — Add Redis

Local Redis:

```text
Docker Compose
```

Dependency:

```text
spring-data-redis
```

Configure using environment variables.

---

[Back to top](#top)

<a id="ticket-142-cache-stock-query"></a>

## TICKET 14.2 — Cache Stock Query

Cache:

```text
GET /api/stocks/{productCode}
```

Key:

```text
stock:{productCode}
```

TTL:

```text
5 minutes
```

Pattern:

```text
Cache Aside
```

Flow:

```text
Redis hit
→ return

Redis miss
→ PostgreSQL
→ Redis
→ return
```

---

[Back to top](#top)

<a id="ticket-143-cache-invalidation"></a>

## TICKET 14.3 — Cache Invalidation

After:

```text
reserve
release
```

invalidate:

```text
stock:{productCode}
```

Do not implement complicated distributed cache consistency.

---

[Back to top](#top)

<a id="phase-15-spring-security"></a>

# PHASE 15 — Spring Security with Keycloak

---

[Back to top](#top)

<a id="ticket-151-jwt-authentication"></a>

## TICKET 15.1 — Keycloak Authentication

Add Spring Security OAuth2 Resource Server support and use Keycloak as the identity provider.

Run Keycloak for local development and create:

```text
Realm: mini-omnichannel
Client: mini-omnichannel-api
Roles: CUSTOMER, ADMIN
Users:
  customer/password -> CUSTOMER
  admin/password -> ADMIN
```

Do not build an application-owned login endpoint. Tokens should be obtained from Keycloak:

```text
POST /realms/mini-omnichannel/protocol/openid-connect/token
```

Services validate Keycloak-issued JWT access tokens using issuer metadata:

```text
spring.security.oauth2.resourceserver.jwt.issuer-uri
```

Implement local configuration so the issuer URL can be changed by environment variable.

Map Keycloak realm/client roles into Spring Security authorities.

Do not build:

```text
POST /api/auth/login
registration
forgot password
refresh token
user database
application-signed JWT
```

---

[Back to top](#top)

<a id="ticket-152-authorization"></a>

## TICKET 15.2 — Authorization

Roles:

```text
CUSTOMER
ADMIN
```

Rules:

Customer:

```text
POST /orders
GET /orders/*
POST /orders/*/cancel
```

Admin:

```text
POST /stocks
POST /stocks/*/reserve
POST /stocks/*/release
```

### Expected

No token:

```text
401
```

Wrong role:

```text
403
```

---

[Back to top](#top)

<a id="phase-16-observability"></a>

# PHASE 16 — Observability

---

[Back to top](#top)

<a id="ticket-161-correlation-id"></a>

## TICKET 16.1 — Correlation ID

REST request header:

```text
X-Correlation-Id
```

If absent:

```text
generate UUID
```

Propagate it into Kafka events.

---

[Back to top](#top)

<a id="ticket-162-logging"></a>

## TICKET 16.2 — Logging

Important log fields:

```text
correlationId
eventId
orderNumber
service
operation
result
```

Example concept:

```text
Reserve stock started
Reserve stock successful
Order confirmed
Kafka processing failed
```

Do not log entire objects unnecessarily.

---

[Back to top](#top)

<a id="ticket-163-actuator"></a>

## TICKET 16.3 — Actuator

Enable:

```text
/actuator/health
/actuator/metrics
```

---

[Back to top](#top)

<a id="ticket-164-custom-metrics"></a>

## TICKET 16.4 — Custom Metrics

Create only a few.

Example:

```text
orders.created
orders.confirmed
orders.rejected
stock.reservation.failed
```

---

[Back to top](#top)

<a id="phase-17-unit-testing"></a>

# PHASE 17 — Unit Testing

---

[Back to top](#top)

<a id="ticket-171-order-service-tests"></a>

## TICKET 17.1 — Order Service Tests

JUnit + Mockito.

Cover:

```text
create order
calculate total
confirm
reject
cancel
invalid transition
```

---

[Back to top](#top)

<a id="ticket-172-stock-service-tests"></a>

## TICKET 17.2 — Stock Service Tests

Cover:

```text
reserve success
insufficient stock
release
product not found
duplicate event
```

---

[Back to top](#top)

<a id="ticket-173-notification-tests"></a>

## TICKET 17.3 — Notification Tests

Cover:

```text
confirmed notification
rejected notification
duplicate event
```

Do not target arbitrary coverage percentages.

---

[Back to top](#top)

<a id="phase-18-integration-testing"></a>

# PHASE 18 — Integration Testing

---

[Back to top](#top)

<a id="ticket-181-postgresql-testcontainer"></a>

## TICKET 18.1 — PostgreSQL Testcontainer

Test repository against real PostgreSQL.

Verify:

```text
constraints
queries
transactions
Flyway migration
```

---

[Back to top](#top)

<a id="ticket-182-kafka-integration-test"></a>

## TICKET 18.2 — Kafka Integration Test

Use Kafka Testcontainer.

Test:

```text
ORDER_CREATED
↓
stock consumer
↓
stock changes
↓
STOCK_RESERVED
```

One strong integration test is enough initially.

---

[Back to top](#top)

<a id="ticket-183-redis-integration-test"></a>

## TICKET 18.3 — Redis Integration Test

Optional but useful.

Verify:

```text
DB read
→ cache populated
→ second read uses cache
→ stock change invalidates cache
```

---

[Back to top](#top)

<a id="phase-19-dockerize-applications"></a>

# PHASE 19 — Dockerize Applications

---

[Back to top](#top)

<a id="ticket-191-dockerfile"></a>

## TICKET 19.1 — Dockerfile

Each service has:

```text
Dockerfile
```

Requirements:

```text
Java 21 runtime
Spring Boot JAR
environment-based configuration
```

Optional:

```text
multi-stage build
```

---

[Back to top](#top)

<a id="ticket-192-full-local-docker-compose"></a>

## TICKET 19.2 — Full Local Docker Compose

Docker Compose should run:

```text
order-service
stock-service
notification-service
postgres
kafka
kafka-ui
redis
redis-insight
elasticsearch
kibana
keycloak
```

One command:

```bash
docker compose up --build
```

---

[Back to top](#top)

<a id="ticket-193-local-end-to-end-test"></a>

## TICKET 19.3 — Local End-to-End Test

Prepare stock:

```text
IPHONE = 10
```

Create:

```text
order quantity = 2
```

Verify:

```text
order = CONFIRMED
stock = 8
notification exists
```

Then create:

```text
order quantity = 20
```

Verify:

```text
order = REJECTED
stock remains 8
failure notification exists
```

---

[Back to top](#top)

<a id="phase-20-kubernetes-locally"></a>

# PHASE 20 — Kubernetes Locally

Before AWS, practice basic Kubernetes concepts.

---

[Back to top](#top)

<a id="ticket-201-kubernetes-manifests"></a>

## TICKET 20.1 — Kubernetes Manifests

Create for each application:

```text
Deployment
Service
ConfigMap
Secret
```

Do not deploy Kafka/Postgres/Redis manually to Kubernetes yet.

Use local external infrastructure if needed.

---

[Back to top](#top)

<a id="ticket-202-health-probes"></a>

## TICKET 20.2 — Health Probes

Configure:

```text
readinessProbe
livenessProbe
```

using Spring Boot Actuator.

Understand difference:

```text
readiness
→ can receive traffic?

liveness
→ should Kubernetes restart it?
```

---

[Back to top](#top)

<a id="ticket-203-resources"></a>

## TICKET 20.3 — Resources

Configure simple:

```text
requests
limits
```

for:

```text
CPU
memory
```

Values do not need sophisticated tuning.

---

[Back to top](#top)

<a id="phase-21-helm"></a>

# PHASE 21 — Helm

Goal:

> Replace the hand-written application manifests from Phase 20 with a reusable Helm chart while keeping local infrastructure in Docker Compose for now.

---

[Back to top](#top)

<a id="ticket-211-create-application-helm-chart"></a>

## TICKET 21.1 — Create Application Helm Chart

Create one reusable chart if comfortable.

Otherwise one simple chart per application is acceptable.

Values:

```text
image.repository
image.tag
replicaCount
service.port
environment
resources
```

The chart should still support:

```text
readinessProbe
livenessProbe
ConfigMap values
Secret values
```

For local Kubernetes, point application configuration at the Docker Compose infrastructure:

```text
PostgreSQL: host.docker.internal:5436
Kafka: host.docker.internal:9093
Redis: host.docker.internal:6379
Elasticsearch: host.docker.internal:9200
Keycloak: host.docker.internal:8088
```

---

[Back to top](#top)

<a id="ticket-212-environment-values"></a>

## TICKET 21.2 — Environment Values

Create:

```text
values-local.yaml
values-aws.yaml
```

Goal:

```text
same chart
different configuration
```

Local values should use locally built images:

```text
mini-omnichannel/order-service:local
mini-omnichannel/stock-service:local
mini-omnichannel/notification-service:local
```

AWS values should keep placeholders for:

```text
ECR image repositories
RDS endpoints
MSK bootstrap servers
ElastiCache endpoint
JWT issuer/JWK/token endpoints
existing Kubernetes Secrets for DB credentials
```

---

[Back to top](#top)

<a id="phase-22-aws-terraform-foundation"></a>

# PHASE 22 — AWS Terraform Foundation

Important rule:

> AWS environment is temporary.

Workflow:

```text
terraform apply
→ practice
→ test
→ terraform destroy
```

Do not leave costly resources running.

---

[Back to top](#top)

<a id="ticket-221-terraform-bootstrap"></a>

## TICKET 22.1 — Terraform Bootstrap

Create:

```text
infra/terraform/
```

Files:

```text
providers.tf
variables.tf
main.tf
outputs.tf
```

Configure AWS provider.

Commands:

```bash
terraform init
terraform fmt
terraform validate
terraform plan
```

---

[Back to top](#top)

<a id="ticket-222-terraform-variables"></a>

## TICKET 22.2 — Terraform Variables

At minimum:

```text
aws_region
project_name
environment
```

Example:

```text
project_name = mini-omnichannel
environment = dev
```

Use tags consistently.

---

[Back to top](#top)

<a id="phase-23-aws-networking"></a>

# PHASE 23 — AWS Networking

---

[Back to top](#top)

<a id="ticket-231-vpc"></a>

## TICKET 23.1 — VPC

Create:

```text
VPC
```

Example CIDR:

```text
10.0.0.0/16
```

---

[Back to top](#top)

<a id="ticket-232-subnets"></a>

## TICKET 23.2 — Subnets

Create:

```text
2 public subnets
2 private subnets
```

Across:

```text
2 availability zones
```

Goal is learning, not high availability benchmarking.

---

[Back to top](#top)

<a id="ticket-233-internet-gateway"></a>

## TICKET 23.3 — Internet Gateway

Public subnets should have route:

```text
0.0.0.0/0
→ Internet Gateway
```

---

[Back to top](#top)

<a id="ticket-234-nat-strategy"></a>

## TICKET 23.4 — NAT Strategy

Because this project prioritizes cost:

Avoid unnecessary NAT Gateway usage if possible.

If NAT is required for a learning exercise:

```text
create
test
destroy immediately afterward
```

Document why private workloads normally need outbound connectivity.

---

[Back to top](#top)

<a id="ticket-235-security-groups"></a>

## TICKET 23.5 — Security Groups

Create separate security groups for:

```text
EKS
RDS
MSK
ElastiCache
```

Use least-open rules practical for the exercise.

Avoid:

```text
0.0.0.0/0
```

for database/cache/Kafka.

---

[Back to top](#top)

<a id="phase-24-ecr"></a>

# PHASE 24 — ECR

---

[Back to top](#top)

<a id="ticket-241-create-repositories"></a>

## TICKET 24.1 — Create Repositories

Terraform creates:

```text
mini-omnichannel-order
mini-omnichannel-stock
mini-omnichannel-notification
```

---

[Back to top](#top)

<a id="ticket-242-push-images"></a>

## TICKET 24.2 — Push Images

Flow:

```text
mvn package
↓
docker build
↓
docker tag
↓
ECR login
↓
docker push
```

Verify images in ECR.

---

[Back to top](#top)

<a id="phase-25-eks"></a>

# PHASE 25 — EKS

---

[Back to top](#top)

<a id="ticket-251-create-eks-cluster"></a>

## TICKET 25.1 — Create EKS Cluster

Terraform creates:

```text
EKS cluster
```

Use a small learning configuration.

Do not introduce:

```text
multiple node groups
spot strategy
GPU
advanced autoscaling
```

---

[Back to top](#top)

<a id="ticket-252-worker-nodes"></a>

## TICKET 25.2 — Worker Nodes

Create minimal managed node group suitable for running:

```text
3 Spring Boot services
```

Later Camunda may require increased capacity.

Do not permanently leave nodes running.

---

[Back to top](#top)

<a id="ticket-253-configure-kubectl"></a>

## TICKET 25.3 — Configure kubectl

After Terraform:

```bash
aws eks update-kubeconfig ...
```

Verify:

```bash
kubectl get nodes
```

---

[Back to top](#top)

<a id="ticket-254-create-namespace"></a>

## TICKET 25.4 — Create Namespace

Use:

```text
omnichannel
```

Deploy applications there.

---

[Back to top](#top)

<a id="phase-26-rds-postgresql"></a>

# PHASE 26 — RDS PostgreSQL

---

[Back to top](#top)

<a id="ticket-261-create-rds"></a>

## TICKET 26.1 — Create RDS

Terraform creates PostgreSQL RDS.

Keep instance size small.

Do not enable unnecessary expensive options.

---

[Back to top](#top)

<a id="ticket-262-private-database"></a>

## TICKET 26.2 — Private Database

RDS must not be directly exposed to public internet.

Only application workloads should access database port.

---

[Back to top](#top)

<a id="ticket-263-service-databases"></a>

## TICKET 26.3 — Service Databases

Create logically separated databases or schemas:

```text
sc-order
sc-stock
sc-notification
```

For this practice project, one RDS instance is enough.

---

[Back to top](#top)

<a id="ticket-264-kubernetes-db-configuration"></a>

## TICKET 26.4 — Kubernetes DB Configuration

Provide:

```text
DB_HOST
DB_PORT
DB_NAME
DB_USERNAME
DB_PASSWORD
```

through Kubernetes configuration.

Do not commit passwords to Git.

---

[Back to top](#top)

<a id="phase-27-amazon-msk"></a>

# PHASE 27 — Amazon MSK

---

[Back to top](#top)

<a id="ticket-271-create-msk"></a>

## TICKET 27.1 — Create MSK

Create minimal MSK configuration suitable for learning.

Do not overconfigure:

```text
custom broker tuning
large broker count
advanced monitoring
```

Goal:

```text
Spring Boot producer/consumer
↔
AWS MSK
```

---

[Back to top](#top)

<a id="ticket-272-replace-local-kafka-configuration"></a>

## TICKET 27.2 — Replace Local Kafka Configuration

Local:

```text
KAFKA_BOOTSTRAP_SERVERS=kafka:9092
```

AWS:

```text
KAFKA_BOOTSTRAP_SERVERS=<MSK brokers>
```

No business code changes.

---

[Back to top](#top)

<a id="ticket-273-verify-kafka-flow-in-aws"></a>

## TICKET 27.3 — Verify Kafka Flow in AWS

Create order.

Verify:

```text
order-service
→ MSK
→ stock-service
→ MSK
→ order-service
→ notification-service
```

---

[Back to top](#top)

<a id="phase-28-elasticache"></a>

# PHASE 28 — ElastiCache

---

[Back to top](#top)

<a id="ticket-281-create-redis"></a>

## TICKET 28.1 — Create Redis

Terraform creates ElastiCache Redis.

Use minimum practical configuration for learning.

Keep it private.

---

[Back to top](#top)

<a id="ticket-282-replace-local-redis-configuration"></a>

## TICKET 28.2 — Replace Local Redis Configuration

Local:

```text
REDIS_HOST=redis
```

AWS:

```text
REDIS_HOST=<elasticache-endpoint>
```

Application behavior remains unchanged.

---

[Back to top](#top)

<a id="phase-29-deploy-applications-to-eks"></a>

# PHASE 29 — Deploy Applications to EKS

---

[Back to top](#top)

<a id="ticket-291-order-service-deployment"></a>

## TICKET 29.1 — Order Service Deployment

Use Helm.

Image:

```text
ECR order-service
```

Configuration:

```text
RDS
MSK
Redis
JWT
```

Verify:

```bash
kubectl get pods
kubectl logs ...
```

---

[Back to top](#top)

<a id="ticket-292-stock-service-deployment"></a>

## TICKET 29.2 — Stock Service Deployment

Same pattern.

Verify:

```text
Kafka connectivity
PostgreSQL connectivity
Redis connectivity
```

---

[Back to top](#top)

<a id="ticket-293-notification-service-deployment"></a>

## TICKET 29.3 — Notification Service Deployment

Verify:

```text
Kafka consumption
database write
```

---

[Back to top](#top)

<a id="phase-30-aws-external-access"></a>

# PHASE 30 — AWS External Access

---

[Back to top](#top)

<a id="ticket-301-kubernetes-ingress-aws-load-balancer"></a>

## TICKET 30.1 — Kubernetes Ingress / AWS Load Balancer

Expose:

```text
order-service
```

Externally.

Optionally expose:

```text
stock-service
```

for testing/admin practice.

Do not expose:

```text
notification-service
```

unless necessary.

---

[Back to top](#top)

<a id="ticket-302-test-public-endpoint"></a>

## TICKET 30.2 — Test Public Endpoint

Call:

```text
POST /api/orders
```

from your computer.

Verify request reaches EKS.

---

[Back to top](#top)

<a id="phase-31-cloudwatch"></a>

# PHASE 31 — CloudWatch

---

[Back to top](#top)

<a id="ticket-311-container-logs"></a>

## TICKET 31.1 — Container Logs

Send EKS/application logs to CloudWatch.

Goal:

Given:

```text
orderNumber
```

find related logs.

---

[Back to top](#top)

<a id="ticket-312-troubleshooting-exercise"></a>

## TICKET 31.2 — Troubleshooting Exercise

Deliberately misconfigure one environment variable.

Example:

```text
wrong DB host
```

Observe:

```text
pod state
kubectl describe
kubectl logs
CloudWatch
```

Fix configuration.

---

[Back to top](#top)

<a id="phase-32-aws-end-to-end-scenario"></a>

# PHASE 32 — AWS End-to-End Scenario

---

[Back to top](#top)

<a id="ticket-321-successful-order"></a>

## TICKET 32.1 — Successful Order

Prepare:

```text
stock = 10
```

Create:

```text
quantity = 2
```

Verify:

```text
ALB/Ingress
↓
order-service
↓
RDS
↓
MSK
↓
stock-service
↓
RDS
↓
MSK
↓
order-service CONFIRMED
↓
notification-service
```

Final:

```text
stock = 8
order = CONFIRMED
notification = ORDER_CONFIRMED
```

---

[Back to top](#top)

<a id="ticket-322-failed-order"></a>

## TICKET 32.2 — Failed Order

Available:

```text
2
```

Request:

```text
10
```

Expected:

```text
order = REJECTED
stock unchanged
notification = ORDER_REJECTED
```

---

[Back to top](#top)

<a id="ticket-323-duplicate-event"></a>

## TICKET 32.3 — Duplicate Event

Send same:

```text
eventId
```

twice.

Expected:

```text
stock modified once
```

---

[Back to top](#top)

<a id="ticket-324-retry-dlt"></a>

## TICKET 32.4 — Retry / DLT

Trigger temporary/permanent error.

Observe:

```text
retry
↓
exponential backoff
↓
DLT if exhausted
```

---

[Back to top](#top)

<a id="phase-33-destroy-aws-environment"></a>

# PHASE 33 — Destroy AWS Environment

Mandatory after practice.

---

[Back to top](#top)

<a id="ticket-331-destroy"></a>

## TICKET 33.1 — Destroy

Run:

```bash
terraform plan -destroy
terraform destroy
```

Verify removal of:

```text
EKS
worker nodes
MSK
RDS
ElastiCache
load balancers
NAT Gateway if created
```

Check AWS console afterward.

This ticket is part of the exercise, not optional cleanup.

---

[Back to top](#top)

<a id="phase-34-camunda-8-local"></a>

# PHASE 34 — Camunda 8 Local

Do this only after Kafka choreography works.

---

[Back to top](#top)

<a id="ticket-341-run-camunda-locally"></a>

## TICKET 34.1 — Run Camunda Locally

Add Camunda 8 using Docker Compose.

Minimum goal:

```text
Zeebe
Operate
```

Optionally Tasklist if needed.

Do not integrate every Camunda component.

---

[Back to top](#top)

<a id="ticket-342-create-bpmn"></a>

## TICKET 34.2 — Create BPMN

Workflow:

```text
Start
 ↓
Reserve Stock
 ↓
Gateway
 ├─ success → Confirm Order
 │             ↓
 │           Notify
 │
 └─ failure → Reject Order
               ↓
             Notify
 ↓
End
```

---

[Back to top](#top)

<a id="phase-35-camunda-workers"></a>

# PHASE 35 — Camunda Workers

---

[Back to top](#top)

<a id="ticket-351-reserve-stock-worker"></a>

## TICKET 35.1 — Reserve Stock Worker

Job type:

```text
reserve-stock
```

Inputs:

```text
orderNumber
items
```

Worker calls existing stock business logic.

Do not duplicate business logic inside worker.

---

[Back to top](#top)

<a id="ticket-352-confirm-order-worker"></a>

## TICKET 35.2 — Confirm Order Worker

Job type:

```text
confirm-order
```

Updates:

```text
PENDING → CONFIRMED
```

---

[Back to top](#top)

<a id="ticket-353-reject-order-worker"></a>

## TICKET 35.3 — Reject Order Worker

Job type:

```text
reject-order
```

Updates:

```text
PENDING → REJECTED
```

---

[Back to top](#top)

<a id="ticket-354-notification-worker"></a>

## TICKET 35.4 — Notification Worker

Job type:

```text
send-notification
```

Creates notification record.

---

[Back to top](#top)

<a id="phase-36-camunda-retry"></a>

# PHASE 36 — Camunda Retry

---

[Back to top](#top)

<a id="ticket-361-simulated-technical-failure"></a>

## TICKET 36.1 — Simulated Technical Failure

Make one worker fail temporarily.

Example:

```text
first 2 calls throw timeout
third succeeds
```

Observe:

```text
job retries
```

---

[Back to top](#top)

<a id="ticket-362-incident"></a>

## TICKET 36.2 — Incident

Force all retries to fail.

Observe incident through:

```text
Operate
```

Resolve problem.

Retry workflow.

Goal:

Understand operational visibility.

---

[Back to top](#top)

<a id="phase-37-compensation"></a>

# PHASE 37 — Compensation

---

[Back to top](#top)

<a id="ticket-371-compensation-scenario"></a>

## TICKET 37.1 — Compensation Scenario

Add simulated step:

```text
Reserve Stock
↓
Confirm Order
```

Force confirmation to fail permanently after stock reservation.

Expected:

```text
Release Stock
↓
Reject Order
```

---

[Back to top](#top)

<a id="ticket-372-idempotent-compensation"></a>

## TICKET 37.2 — Idempotent Compensation

Retrying:

```text
release stock
```

must not increase inventory twice.

---

[Back to top](#top)

<a id="phase-38-optional-camunda-on-aws"></a>

# PHASE 38 — Optional Camunda on AWS

Do only if you specifically want Kubernetes/Camunda deployment practice.

Do not make this required for completing the project.

---

[Back to top](#top)

<a id="ticket-381-camunda-helm-deployment"></a>

## TICKET 38.1 — Camunda Helm Deployment

Deploy Camunda 8 to EKS using its Helm chart.

Goal is deployment practice.

Do not customize dozens of Helm options.

Learn:

```text
helm repo
helm values
helm install
helm upgrade
helm uninstall
```

---

[Back to top](#top)

<a id="ticket-382-connect-spring-boot-workers"></a>

## TICKET 38.2 — Connect Spring Boot Workers

AWS Spring Boot services should connect to Zeebe running in EKS.

Verify:

```text
start process
↓
workers receive jobs
↓
workflow completes
```

---

[Back to top](#top)

<a id="phase-39-interview-review"></a>

# PHASE 39 — Interview Review

After implementation, stop coding.

Review what you built.

---

[Back to top](#top)

<a id="ticket-391-explain-order-flow"></a>

## TICKET 39.1 — Explain Order Flow

Without opening source code, explain:

```text
POST order
↓
database
↓
Kafka
↓
stock
↓
Kafka
↓
order
↓
notification
```

Target:

```text
30–60 seconds
```

---

[Back to top](#top)

<a id="ticket-392-explain-kafka"></a>

## TICKET 39.2 — Explain Kafka

Be able to answer:

```text
Why Kafka?
What is a topic?
What is a partition?
Why use orderNumber as key?
What is a consumer group?
What is an offset?
What happens on consumer failure?
Can messages duplicate?
How do you handle duplicates?
How does retry work?
What is DLT?
```

---

[Back to top](#top)

<a id="ticket-393-explain-transactions"></a>

## TICKET 39.3 — Explain Transactions

Be able to explain:

```text
Why @Transactional?
What happens if reservation of item 2 fails?
Why can't one DB transaction cover two microservices?
```

---

[Back to top](#top)

<a id="ticket-394-explain-redis"></a>

## TICKET 39.4 — Explain Redis

Answer:

```text
Why Redis?
Why cache stock reads?
What is cache-aside?
What is TTL?
How do you invalidate?
What happens if Redis is down?
```

---

[Back to top](#top)

<a id="ticket-395-explain-kubernetes"></a>

## TICKET 39.5 — Explain Kubernetes

Answer:

```text
Pod
Deployment
Service
Ingress
ConfigMap
Secret
readiness probe
liveness probe
requests
limits
```

---

[Back to top](#top)

<a id="ticket-396-explain-aws-architecture"></a>

## TICKET 39.6 — Explain AWS Architecture

Be able to draw:

```text
Internet
  ↓
AWS Load Balancer
  ↓
EKS
├── order
├── stock
└── notification

EKS
├── RDS
├── MSK
└── ElastiCache

Images → ECR
Logs  → CloudWatch
Infra → Terraform
```

Then explain why each service exists.

---

[Back to top](#top)

<a id="ticket-397-explain-camunda-migration"></a>

## TICKET 39.7 — Explain Camunda Migration

Answer:

```text
Why was Kafka choreography enough initially?

What becomes difficult when workflow grows?

What does Camunda add?

Does Camunda replace Kafka?

How do retries work?

Why must workers be idempotent?

What is compensation?

What is an incident?
```

---

[Back to top](#top)

<a id="final-definition-of-done"></a>

# Final Definition of Done

The project is complete when you can perform this sequence:

```text
docker compose up
↓
create stock
↓
create order
↓
Kafka processes order
↓
stock reserved
↓
order confirmed
↓
notification created
```

And you can deploy the equivalent environment temporarily to AWS:

```text
Terraform
↓
VPC
↓
ECR
↓
EKS
↓
RDS
↓
MSK
↓
ElastiCache
↓
Deploy Helm charts
↓
Test
↓
Inspect CloudWatch
↓
terraform destroy
```

Then demonstrate the orchestration version:

```text
Order
↓
Camunda BPMN
↓
Reserve Stock
↓
Confirm/Reject
↓
Notification
↓
Compensation on failure
```

---

[Back to top](#top)

<a id="scope-guardrails"></a>

# Scope Guardrails

Do **not** add these unless specifically studying them:

```text
frontend
payment-service
customer-service
catalog-service
multiple warehouses
real email/SMS
API Gateway
service mesh
Istio
CQRS
event sourcing
multi-region
advanced autoscaling
distributed tracing platform
complex user management
OAuth provider
real payment gateway
```

Keep asking:

> Does this feature help me review something likely to appear in my interview?

If no:

```text
skip it
```

---

[Back to top](#top)

<a id="recommended-fast-implementation-order"></a>

# Recommended Fast Implementation Order

Follow this exact order:

```text
1  Bootstrap services
2  Stock CRUD
3  Order CRUD
4  Notification storage
5  Flyway
6  PostgreSQL Docker
7  Kafka Docker
8  OrderCreated
9  Stock consumer
10 Confirm/reject order
11 Notification consumer
12 Idempotency
13 Retry
14 DLT
15 Cancellation
16 Redis
17 Security
18 Unit tests
19 Integration tests
20 Dockerize apps
21 Full Docker Compose
22 Kubernetes basics
23 Helm
24 Terraform
25 VPC
26 ECR
27 EKS
28 RDS
29 MSK
30 ElastiCache
31 Deploy applications
32 CloudWatch
33 AWS end-to-end test
34 Terraform destroy
35 Camunda local
36 BPMN
37 Workers
38 Retry/incidents
39 Compensation
40 Optional Camunda on EKS
41 Interview review
```

[Back to top](#top)

<a id="priority-levels"></a>

## Priority Levels

If interview time becomes limited:

### Must Do

```text
Spring Boot
JPA
PostgreSQL
Kafka
idempotency
retry/DLT
Redis
Docker
tests
```

### Strongly Recommended

```text
Kubernetes
Helm
EKS
RDS
MSK
CloudWatch
Terraform
Camunda
```

### Optional

```text
Camunda on AWS
advanced Kubernetes
autoscaling experiments
```

The project should remain something you can **finish**, not another large system that stays half-built.



