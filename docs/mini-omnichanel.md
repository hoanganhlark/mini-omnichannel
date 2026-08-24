# Mini Omnichannel — Detailed Implementation Tickets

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

# PHASE 1 — Basic Spring Boot Services

Goal:

> Get all three services running with PostgreSQL and REST before Kafka.

---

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

# PHASE 2 — Stock Service

---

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

# PHASE 3 — Order Service

---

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

# PHASE 4 — Notification Service

---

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

## TICKET 4.2 — Notification Query API

Endpoints:

```text
GET /api/notifications
GET /api/notifications/order/{orderNumber}
```

Purpose:

Debugging and demonstration.

---

# PHASE 5 — Database Migration

---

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

# PHASE 6 — Local Infrastructure

---

## TICKET 6.1 — PostgreSQL Docker

Run one PostgreSQL container locally.

Create logically separated databases:

```text
order_db
stock_db
notification_db
```

All services may share one PostgreSQL server.

Do not create three PostgreSQL containers.

---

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

# PHASE 7 — Kafka

Goal:

> Convert the order workflow from REST coordination to asynchronous events.

---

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

## TICKET 7.8 — Notification Consumer

Notification service consumes:

```text
ORDER_CONFIRMED
ORDER_REJECTED
```

Create corresponding notification record.

---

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

# PHASE 9 — Partitioning

---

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

# PHASE 10 — Idempotency

This phase is important.

---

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

## TICKET 10.3 — Idempotent Notification

Duplicate:

```text
ORDER_CONFIRMED
```

must not produce duplicate notification records.

---

# PHASE 11 — Kafka Retry

---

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

# PHASE 12 — Dead Letter Topic

---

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

# PHASE 13 — Cancellation Saga

---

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

# PHASE 14 — Redis

---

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

# PHASE 15 — Spring Security

---

## TICKET 15.1 — JWT Authentication

Add Spring Security.

Provide simple endpoint:

```text
POST /api/auth/login
```

For practice, users may be defined in memory.

Example:

```text
customer/password
admin/password
```

Return signed JWT.

Do not build:

```text
registration
forgot password
refresh token
user database
```

---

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

# PHASE 16 — Observability

---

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

## TICKET 16.3 — Actuator

Enable:

```text
/actuator/health
/actuator/metrics
```

---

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

# PHASE 17 — Unit Testing

---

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

## TICKET 17.3 — Notification Tests

Cover:

```text
confirmed notification
rejected notification
duplicate event
```

Do not target arbitrary coverage percentages.

---

# PHASE 18 — Integration Testing

---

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

# PHASE 19 — Dockerize Applications

---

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

## TICKET 19.2 — Full Local Docker Compose

Docker Compose should run:

```text
order-service
stock-service
notification-service
postgres
kafka
redis
```

One command:

```bash
docker compose up --build
```

---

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

# PHASE 20 — Kubernetes Locally

Before AWS, practice basic Kubernetes concepts.

---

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

# PHASE 21 — Helm

---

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

---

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

---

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

# PHASE 23 — AWS Networking

---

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

## TICKET 23.3 — Internet Gateway

Public subnets should have route:

```text
0.0.0.0/0
→ Internet Gateway
```

---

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

# PHASE 24 — ECR

---

## TICKET 24.1 — Create Repositories

Terraform creates:

```text
mini-omnichannel-order
mini-omnichannel-stock
mini-omnichannel-notification
```

---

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

# PHASE 25 — EKS

---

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

## TICKET 25.2 — Worker Nodes

Create minimal managed node group suitable for running:

```text
3 Spring Boot services
```

Later Camunda may require increased capacity.

Do not permanently leave nodes running.

---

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

## TICKET 25.4 — Create Namespace

Use:

```text
omnichannel
```

Deploy applications there.

---

# PHASE 26 — RDS PostgreSQL

---

## TICKET 26.1 — Create RDS

Terraform creates PostgreSQL RDS.

Keep instance size small.

Do not enable unnecessary expensive options.

---

## TICKET 26.2 — Private Database

RDS must not be directly exposed to public internet.

Only application workloads should access database port.

---

## TICKET 26.3 — Service Databases

Create logically separated databases or schemas:

```text
order_db
stock_db
notification_db
```

For this practice project, one RDS instance is enough.

---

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

# PHASE 27 — Amazon MSK

---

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

# PHASE 28 — ElastiCache

---

## TICKET 28.1 — Create Redis

Terraform creates ElastiCache Redis.

Use minimum practical configuration for learning.

Keep it private.

---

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

# PHASE 29 — Deploy Applications to EKS

---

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

## TICKET 29.2 — Stock Service Deployment

Same pattern.

Verify:

```text
Kafka connectivity
PostgreSQL connectivity
Redis connectivity
```

---

## TICKET 29.3 — Notification Service Deployment

Verify:

```text
Kafka consumption
database write
```

---

# PHASE 30 — AWS External Access

---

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

## TICKET 30.2 — Test Public Endpoint

Call:

```text
POST /api/orders
```

from your computer.

Verify request reaches EKS.

---

# PHASE 31 — CloudWatch

---

## TICKET 31.1 — Container Logs

Send EKS/application logs to CloudWatch.

Goal:

Given:

```text
orderNumber
```

find related logs.

---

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

# PHASE 32 — AWS End-to-End Scenario

---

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

# PHASE 33 — Destroy AWS Environment

Mandatory after practice.

---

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

# PHASE 34 — Camunda 8 Local

Do this only after Kafka choreography works.

---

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

# PHASE 35 — Camunda Workers

---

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

## TICKET 35.4 — Notification Worker

Job type:

```text
send-notification
```

Creates notification record.

---

# PHASE 36 — Camunda Retry

---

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

# PHASE 37 — Compensation

---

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

## TICKET 37.2 — Idempotent Compensation

Retrying:

```text
release stock
```

must not increase inventory twice.

---

# PHASE 38 — Optional Camunda on AWS

Do only if you specifically want Kubernetes/Camunda deployment practice.

Do not make this required for completing the project.

---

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

# PHASE 39 — Interview Review

After implementation, stop coding.

Review what you built.

---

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

## TICKET 39.3 — Explain Transactions

Be able to explain:

```text
Why @Transactional?
What happens if reservation of item 2 fails?
Why can't one DB transaction cover two microservices?
```

---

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
