# Local Kubernetes Manifests

These manifests deploy only the three Spring Boot applications. PostgreSQL, Kafka, Redis, Elasticsearch, and Keycloak stay outside Kubernetes for this phase.

## Build Local Images

From the repository root:

```powershell
docker build -f service/order-service/Dockerfile -t mini-omnichannel/order-service:local service
docker build -f service/stock-service/Dockerfile -t mini-omnichannel/stock-service:local service
docker build -f service/notification-service/Dockerfile -t mini-omnichannel/notification-service:local service
```

## Start External Infrastructure

```powershell
docker compose up -d postgres kafka redis elasticsearch keycloak
```

The Kubernetes manifests use `host.docker.internal` to reach that Docker Compose infrastructure from pods. If your local Kubernetes runtime does not support that name, replace it in the ConfigMaps with the equivalent host address for your runtime.

## Apply

```powershell
kubectl apply -k infra/kubernetes
kubectl -n omnichannel get pods
kubectl -n omnichannel get services
```

## Check Health

```powershell
kubectl -n omnichannel port-forward service/order-service 8090:8090
kubectl -n omnichannel port-forward service/stock-service 8091:8091
kubectl -n omnichannel port-forward service/notification-service 8092:8092
```

Then call `/actuator/health`, `/actuator/health/readiness`, or `/actuator/health/liveness` on the forwarded port.
