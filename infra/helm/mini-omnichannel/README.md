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

Create the secrets from local values after the RDS instance is available:

```powershell
kubectl -n omnichannel create secret generic order-service-db-secret --from-literal=DB_USERNAME=omniadmin --from-literal=DB_PASSWORD="<password>"
kubectl -n omnichannel create secret generic stock-service-db-secret --from-literal=DB_USERNAME=omniadmin --from-literal=DB_PASSWORD="<password>"
kubectl -n omnichannel create secret generic notification-service-db-secret --from-literal=DB_USERNAME=omniadmin --from-literal=DB_PASSWORD="<password>"
```

Use Terraform outputs to replace the AWS placeholders:

```powershell
terraform -chdir=infra/terraform output ecr_repository_urls
terraform -chdir=infra/terraform output -raw rds_endpoint
terraform -chdir=infra/terraform output -raw msk_bootstrap_brokers
terraform -chdir=infra/terraform output -raw redis_primary_endpoint
```

Install or upgrade the AWS deployment:

```powershell
helm upgrade --install mini-omnichannel infra/helm/mini-omnichannel -f infra/helm/mini-omnichannel/values-aws.yaml --namespace omnichannel
kubectl -n omnichannel get pods
kubectl -n omnichannel logs deploy/order-service
kubectl -n omnichannel get ingress
```

`values-aws.yaml` enables an ALB ingress for `order-service` only. After AWS assigns the load balancer address, test the public order endpoint from your machine:

```powershell
$hostName = kubectl -n omnichannel get ingress mini-omnichannel -o jsonpath="{.status.loadBalancer.ingress[0].hostname}"
Invoke-RestMethod -Method Post -Uri "http://$hostName/api/orders" -ContentType "application/json" -Body '{"items":[{"productCode":"IPHONE-15","quantity":1,"unitPrice":800}]}'
```
