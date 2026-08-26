# Mini Omnichannel Testing Guide

## Purpose
This guide helps QA validate the local mini-omnichannel flow after the Docker stack is running.

## Service Map
| Service | Port | Main API |
| --- | --- | --- |
| Order Service | `8090` | `/api/orders` |
| Stock Service | `8091` | `/api/stocks` |
| Notification Service | `8092` | `/api/notifications` |
| Keycloak | `8088` | Login and tokens |
| Kafka UI | `8085` | Event topic check |
| Kibana | `5601` | Search/log visibility |

## Business Flow
1. Customer creates an order.
2. Order Service saves the order as `PENDING` and publishes an order event.
3. Stock Service reserves stock for the ordered products.
4. If stock is available, Stock Service publishes success and the order becomes `CONFIRMED`.
5. If stock is missing or insufficient, Stock Service publishes failure and the order becomes `REJECTED`.
6. Notification Service creates a notification when the order is confirmed, rejected, or cancelled.
7. A confirmed order can be cancelled. Stock is released, then the order becomes `CANCELLED`.

## Example Test Data
Use these products when seed data is available, or create equivalent stock records before testing.

| Product Code | Product Name | Quantity | Use Case |
| --- | --- | ---: | --- |
| `IPHONE-15` | iPhone 15 | 25 | Confirmed order |
| `AIRPODS-PRO` | AirPods Pro | 8 | Multi-item order |
| `MACBOOK-AIR` | MacBook Air | 3 | Low-stock check |
| `SAMSUNG-S24` | Samsung Galaxy S24 | 0 | Rejected order |

Example seeded orders:

| Order Number | Status | Use Case |
| --- | --- | --- |
| `ORD-SEED-PENDING-001` | `PENDING` | Pending order lookup |
| `ORD-SEED-CONFIRMED-001` | `CONFIRMED` | Cancellation test |
| `ORD-SEED-REJECTED-001` | `REJECTED` | Rejected order lookup |
| `ORD-SEED-CANCELLED-001` | `CANCELLED` | Cancelled order lookup |

## Setup
Start the local stack:

```bash
docker compose up --build
```

Get a customer token and an admin token from Keycloak. Use:

| User | Password | Role |
| --- | --- | --- |
| `customer` | `password` | Create and view orders |
| `admin` | `password` | Manage stock and view notifications |

## Scenario 1: Confirmed Order
**Goal:** Confirm that an order is created, stock is reserved, and a notification is generated.

**Precondition:** `IPHONE-15` has available stock.

**Steps:**
1. Create an order with customer token:

```json
{
  "items": [
    {
      "productCode": "IPHONE-15",
      "quantity": 2,
      "unitPrice": 799.00
    }
  ]
}
```

2. Wait a few seconds for events to process.
3. Check the order by order number.
4. Check stock for `IPHONE-15`.
5. Check notifications by order number.

**Expected Result:**
- Order status is `CONFIRMED`.
- `IPHONE-15` stock decreases by `2`.
- Notification exists with type `ORDER_CONFIRMED`.

## Scenario 2: Rejected Order
**Goal:** Confirm that insufficient stock rejects the order and creates a rejection notification.

**Precondition:** `SAMSUNG-S24` has `0` available stock.

**Input:**

```json
{
  "items": [
    {
      "productCode": "SAMSUNG-S24",
      "quantity": 1,
      "unitPrice": 899.00
    }
  ]
}
```

**Expected Result:**
- Order status becomes `REJECTED`.
- `SAMSUNG-S24` stock remains `0`.
- Notification exists with type `ORDER_REJECTED`.

## Scenario 3: Cancel Confirmed Order
**Goal:** Confirm that cancelling a confirmed order releases stock.

**Precondition:** Use `ORD-SEED-CONFIRMED-001`, or create a new confirmed order first.

**Steps:**
1. Send cancel request for the confirmed order.
2. Wait a few seconds for stock release.
3. Check the order again.
4. Check stock for the product used by the order.
5. Check notifications by order number.

**Expected Result:**
- Order status becomes `CANCELLED`.
- Stock is released back to the product.
- Notification exists with type `ORDER_CANCELLED`.

## Scenario 4: Order Search
**Goal:** Confirm that QA can find orders after they are created or updated.

**Steps:**
1. Search orders from Order Service.
2. Filter by status, order number, or product code when needed.

**Expected Result:**
- Created orders are searchable.
- Status matches the latest order state.

## Common Checks
- Health endpoints return `UP` for all three services.
- Kafka UI shows order and stock event topics.
- Re-running the same lookup does not create duplicate notifications.
- Invalid product code should reject or fail clearly.
- Invalid quantity such as `0` or negative value should return validation error.

