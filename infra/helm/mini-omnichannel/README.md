# Mini Omnichannel Helm Chart

This chart renders the three Spring Boot applications from one reusable template set.

## Local Install

Build the local Docker images first:

```powershell
docker build -f service/order-service/Dockerfile -t mini-omnichannel/order-service:local service
docker build -f service/stock-service/Dockerfile -t mini-omnichannel/stock-service:local service
docker build -f service/notification-service/Dockerfile -t mini-omnichannel/notification-service:local service
```

Start external infrastructure with Docker Compose:

```powershell
docker compose up -d postgres kafka redis elasticsearch keycloak
```

Install the chart:

```powershell
helm upgrade --install mini-omnichannel infra/helm/mini-omnichannel -f infra/helm/mini-omnichannel/values-local.yaml --namespace omnichannel --create-namespace
```

## AWS Values

`values-aws.yaml` keeps the same service definitions but swaps image repositories and infrastructure endpoints for AWS-style placeholders. Later AWS phases should replace those placeholder values with ECR, RDS, MSK, Redis, and identity endpoints.

Database credentials are expected from existing Kubernetes Secrets in AWS. Each Secret should provide:

```text
DB_USERNAME
DB_PASSWORD
```
