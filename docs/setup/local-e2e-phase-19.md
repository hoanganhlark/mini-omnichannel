# Phase 19 Local E2E Check

Start the stack:

```bash
docker compose up --build
```

Fetch tokens:

```bash
ADMIN_TOKEN=$(docker run --rm --network mini-omnichannel_default curlimages/curl:8.10.1 -s -X POST "http://keycloak:8080/realms/mini-omnichannel/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=mini-omnichannel-api" \
  -d "grant_type=password" \
  -d "username=admin" \
  -d "password=password" | jq -r .access_token)

CUSTOMER_TOKEN=$(docker run --rm --network mini-omnichannel_default curlimages/curl:8.10.1 -s -X POST "http://keycloak:8080/realms/mini-omnichannel/protocol/openid-connect/token" \
  -H "Content-Type: application/x-www-form-urlencoded" \
  -d "client_id=mini-omnichannel-api" \
  -d "grant_type=password" \
  -d "username=customer" \
  -d "password=password" | jq -r .access_token)
```

Prepare stock:

```bash
curl -s -X POST http://localhost:8091/api/stocks \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"productCode":"IPHONE","quantity":10}'
```

Create an order that should be confirmed:

```bash
ORDER_NUMBER=$(curl -s -X POST http://localhost:8090/api/orders \
  -H "Authorization: Bearer $CUSTOMER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"items":[{"productCode":"IPHONE","quantity":2}]}' | jq -r .orderNumber)

sleep 10

curl -s -H "Authorization: Bearer $CUSTOMER_TOKEN" "http://localhost:8090/api/orders/$ORDER_NUMBER" | jq .
curl -s -H "Authorization: Bearer $ADMIN_TOKEN" http://localhost:8091/api/stocks/IPHONE | jq .
curl -s -H "Authorization: Bearer $ADMIN_TOKEN" "http://localhost:8092/api/notifications/order/$ORDER_NUMBER" | jq .
```

Expected result:

```text
order status = CONFIRMED
stock quantity = 8
at least one notification exists
```

Create an order that should be rejected:

```bash
REJECTED_ORDER_NUMBER=$(curl -s -X POST http://localhost:8090/api/orders \
  -H "Authorization: Bearer $CUSTOMER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"items":[{"productCode":"IPHONE","quantity":20}]}' | jq -r .orderNumber)

sleep 10

curl -s -H "Authorization: Bearer $CUSTOMER_TOKEN" "http://localhost:8090/api/orders/$REJECTED_ORDER_NUMBER" | jq .
curl -s -H "Authorization: Bearer $ADMIN_TOKEN" http://localhost:8091/api/stocks/IPHONE | jq .
curl -s -H "Authorization: Bearer $ADMIN_TOKEN" "http://localhost:8092/api/notifications/order/$REJECTED_ORDER_NUMBER" | jq .
```

Expected result:

```text
order status = REJECTED
stock quantity remains 8
at least one failure notification exists
```
