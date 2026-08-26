# Mini Omnichannel Operations Guide

This guide covers how to start, stop, monitor, and troubleshoot the local stack through Docker Compose and Kubernetes.

## Prerequisites

Run commands from the repository root:

```powershell
cd C:\Users\thoanganh\Documents\project\mini-omnichannel
```

Required tools:

```powershell
docker version
docker compose version
kubectl version --client
helm version
```

For local Kubernetes, make sure your Kubernetes runtime can reach the host through `host.docker.internal`. Docker Desktop supports this by default.

## Runtime Layout

Docker Compose runs the full local platform:

```text
order-service          http://localhost:8090
stock-service          http://localhost:8091
notification-service   http://localhost:8092
postgres               localhost:5436
kafka                  localhost:9092, host.docker.internal:9093
kafka-ui               http://localhost:8085
redis                  localhost:6379
redis-insight          http://localhost:5540
elasticsearch          http://localhost:9200
kibana                 http://localhost:5601
keycloak               http://localhost:8088
```

The local Kubernetes manifests and Helm chart deploy only the three Spring Boot applications. PostgreSQL, Kafka, Redis, Elasticsearch, and Keycloak still run through Docker Compose.

## Docker Compose

### Start Everything

Build images and start all services:

```powershell
docker compose up --build -d
```

Start without rebuilding:

```powershell
docker compose up -d
```

Start only the shared infrastructure:

```powershell
docker compose up -d postgres kafka kafka-ui redis redis-insight elasticsearch kibana keycloak
```

Start only application services after infrastructure is already running:

```powershell
docker compose up -d order-service stock-service notification-service
```

### Check Status

List containers:

```powershell
docker compose ps
```

Show container resource usage:

```powershell
docker stats
```

Show running processes in the Compose services:

```powershell
docker compose top
```

Watch Docker Compose events:

```powershell
docker compose events
```

Inspect one container:

```powershell
docker inspect mini-omnichannel-order-service
```

### Health Checks

Check application health:

```powershell
Invoke-RestMethod http://localhost:8090/actuator/health
Invoke-RestMethod http://localhost:8091/actuator/health
Invoke-RestMethod http://localhost:8092/actuator/health
```

Check readiness and liveness:

```powershell
Invoke-RestMethod http://localhost:8090/actuator/health/readiness
Invoke-RestMethod http://localhost:8090/actuator/health/liveness
```

Check platform endpoints:

```powershell
Invoke-RestMethod http://localhost:9200/_cluster/health
Invoke-RestMethod http://localhost:8088/realms/mini-omnichannel/.well-known/openid-configuration
```

Check PostgreSQL from inside the container:

```powershell
docker compose exec postgres pg_isready -U postgres -d postgres
```

Check Kafka topics:

```powershell
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9092 --list
```

Check Redis:

```powershell
docker compose exec redis redis-cli ping
```

### Logs

Follow all logs:

```powershell
docker compose logs -f
```

Follow one service:

```powershell
docker compose logs -f order-service
docker compose logs -f stock-service
docker compose logs -f notification-service
```

Show the latest log lines:

```powershell
docker compose logs --tail=200 order-service
```

Search logs for errors:

```powershell
docker compose logs order-service | Select-String -Pattern "ERROR|Exception|WARN"
```

### Shell Access

Open a shell in a service container:

```powershell
docker compose exec order-service sh
docker compose exec stock-service sh
docker compose exec notification-service sh
```

Open PostgreSQL:

```powershell
docker compose exec postgres psql -U postgres -d sc-order
docker compose exec postgres psql -U postgres -d sc-stock
docker compose exec postgres psql -U postgres -d sc-notification
```

Open Redis CLI:

```powershell
docker compose exec redis redis-cli
```

### Restart

Restart all services:

```powershell
docker compose restart
```

Restart one service:

```powershell
docker compose restart order-service
```

Rebuild and recreate one service:

```powershell
docker compose up -d --build order-service
```

### Stop

Stop containers but keep volumes:

```powershell
docker compose stop
```

Stop one service:

```powershell
docker compose stop order-service
```

Stop and remove containers and networks, keeping volumes:

```powershell
docker compose down
```

Stop and remove containers, networks, and local data volumes:

```powershell
docker compose down -v
```

Use `docker compose down -v` only when you intentionally want to reset PostgreSQL, Kafka, Redis, and Elasticsearch local data.

## Kubernetes with Kustomize

Use this path when you want raw Kubernetes manifests.

### Build Local Images

```powershell
docker build -f service/order-service/Dockerfile -t mini-omnichannel/order-service:local service
docker build -f service/stock-service/Dockerfile -t mini-omnichannel/stock-service:local service
docker build -f service/notification-service/Dockerfile -t mini-omnichannel/notification-service:local service
```

### Start External Infrastructure

```powershell
docker compose up -d postgres kafka redis elasticsearch keycloak
```

Kafka must expose the `K8S` listener on `host.docker.internal:9093`, which is already configured in `docker-compose.yml`.

### Deploy

```powershell
kubectl apply -k infra/kubernetes
```

Wait for rollout:

```powershell
kubectl -n omnichannel rollout status deployment/order-service
kubectl -n omnichannel rollout status deployment/stock-service
kubectl -n omnichannel rollout status deployment/notification-service
```

### Check Status

```powershell
kubectl -n omnichannel get all
kubectl -n omnichannel get pods -o wide
kubectl -n omnichannel get deployments
kubectl -n omnichannel get services
kubectl -n omnichannel get configmaps
kubectl -n omnichannel get secrets
```

Watch pods during startup or rollout:

```powershell
kubectl -n omnichannel get pods --watch
```

Show CPU and memory usage if Metrics Server is installed:

```powershell
kubectl top nodes
kubectl -n omnichannel top pods
```

Describe a failing pod:

```powershell
kubectl -n omnichannel describe pod <pod-name>
```

Show recent namespace events:

```powershell
kubectl -n omnichannel get events --sort-by=.lastTimestamp
```

### Logs

Follow logs by deployment:

```powershell
kubectl -n omnichannel logs -f deployment/order-service
kubectl -n omnichannel logs -f deployment/stock-service
kubectl -n omnichannel logs -f deployment/notification-service
```

Show previous container logs after a crash:

```powershell
kubectl -n omnichannel logs deployment/order-service --previous
```

Search application logs:

```powershell
kubectl -n omnichannel logs deployment/order-service | Select-String -Pattern "ERROR|Exception|WARN"
```

### Health Checks

Port-forward services:

```powershell
kubectl -n omnichannel port-forward service/order-service 8090:8090
kubectl -n omnichannel port-forward service/stock-service 8091:8091
kubectl -n omnichannel port-forward service/notification-service 8092:8092
```

Run health checks from another terminal:

```powershell
Invoke-RestMethod http://localhost:8090/actuator/health
Invoke-RestMethod http://localhost:8091/actuator/health
Invoke-RestMethod http://localhost:8092/actuator/health
```

Check readiness and liveness:

```powershell
Invoke-RestMethod http://localhost:8090/actuator/health/readiness
Invoke-RestMethod http://localhost:8090/actuator/health/liveness
```

### Shell Access

```powershell
kubectl -n omnichannel exec -it deployment/order-service -- sh
kubectl -n omnichannel exec -it deployment/stock-service -- sh
kubectl -n omnichannel exec -it deployment/notification-service -- sh
```

### Restart and Scale

Restart deployments:

```powershell
kubectl -n omnichannel rollout restart deployment/order-service
kubectl -n omnichannel rollout restart deployment/stock-service
kubectl -n omnichannel rollout restart deployment/notification-service
```

Scale a service:

```powershell
kubectl -n omnichannel scale deployment/order-service --replicas=2
kubectl -n omnichannel scale deployment/order-service --replicas=1
```

### Stop

Remove application resources created by Kustomize:

```powershell
kubectl delete -k infra/kubernetes
```

Stop external infrastructure:

```powershell
docker compose stop postgres kafka redis elasticsearch keycloak
```

Remove external infrastructure containers and networks:

```powershell
docker compose down
```

## Kubernetes with Helm

Use this path when you want the chart-based deployment.

### Build Local Images

```powershell
docker build -f service/order-service/Dockerfile -t mini-omnichannel/order-service:local service
docker build -f service/stock-service/Dockerfile -t mini-omnichannel/stock-service:local service
docker build -f service/notification-service/Dockerfile -t mini-omnichannel/notification-service:local service
```

### Start External Infrastructure

```powershell
docker compose up -d postgres kafka redis elasticsearch keycloak
```

### Install or Upgrade

```powershell
helm upgrade --install mini-omnichannel infra/helm/mini-omnichannel -f infra/helm/mini-omnichannel/values-local.yaml --namespace omnichannel --create-namespace
```

Wait for rollout:

```powershell
kubectl -n omnichannel rollout status deployment/order-service
kubectl -n omnichannel rollout status deployment/stock-service
kubectl -n omnichannel rollout status deployment/notification-service
```

### Monitor

List releases:

```powershell
helm list -n omnichannel
```

Check rendered resources:

```powershell
kubectl -n omnichannel get all
kubectl -n omnichannel get pods -o wide
```

Check release history:

```powershell
helm history mini-omnichannel -n omnichannel
```

Show chart values currently deployed:

```powershell
helm get values mini-omnichannel -n omnichannel
```

### Logs and Health

```powershell
kubectl -n omnichannel logs -f deployment/order-service
kubectl -n omnichannel logs -f deployment/stock-service
kubectl -n omnichannel logs -f deployment/notification-service
```

```powershell
kubectl -n omnichannel port-forward service/order-service 8090:8090
Invoke-RestMethod http://localhost:8090/actuator/health
```

### Rollback

View revisions:

```powershell
helm history mini-omnichannel -n omnichannel
```

Rollback to a revision:

```powershell
helm rollback mini-omnichannel <revision> -n omnichannel
```

### Stop

Uninstall the release:

```powershell
helm uninstall mini-omnichannel -n omnichannel
```

Delete the namespace if no other resources are needed:

```powershell
kubectl delete namespace omnichannel
```

Stop external infrastructure:

```powershell
docker compose stop postgres kafka redis elasticsearch keycloak
```

## Troubleshooting Checklist

### Docker Compose Service Is Unhealthy

```powershell
docker compose ps
docker compose logs --tail=200 <service-name>
docker inspect <container-name>
```

Common checks:

```powershell
docker compose exec postgres pg_isready -U postgres -d postgres
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9092 --list
docker compose exec redis redis-cli ping
Invoke-RestMethod http://localhost:9200/_cluster/health
```

### Kubernetes Pod Is Pending

```powershell
kubectl -n omnichannel describe pod <pod-name>
kubectl -n omnichannel get events --sort-by=.lastTimestamp
kubectl get nodes
```

Look for image pull errors, missing local images, insufficient CPU or memory, or namespace issues.

### Kubernetes Pod Is CrashLoopBackOff

```powershell
kubectl -n omnichannel logs <pod-name>
kubectl -n omnichannel logs <pod-name> --previous
kubectl -n omnichannel describe pod <pod-name>
```

Check database URLs, Kafka bootstrap servers, Redis host, Elasticsearch URI, and Keycloak issuer/JWK settings.

### Application Cannot Reach Kafka from Kubernetes

Verify Docker Compose Kafka is running:

```powershell
docker compose ps kafka
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9092 --list
```

Verify Kubernetes config points at the host listener:

```powershell
kubectl -n omnichannel get configmap order-service-config -o yaml
kubectl -n omnichannel get configmap stock-service-config -o yaml
kubectl -n omnichannel get configmap notification-service-config -o yaml
```

The local value should be:

```text
KAFKA_BOOTSTRAP_SERVERS=host.docker.internal:9093
```

### Reset Local Data

For Docker Compose:

```powershell
docker compose down -v
docker compose up --build -d
```

For Kubernetes applications:

```powershell
kubectl delete -k infra/kubernetes
kubectl apply -k infra/kubernetes
```

For Helm applications:

```powershell
helm uninstall mini-omnichannel -n omnichannel
helm upgrade --install mini-omnichannel infra/helm/mini-omnichannel -f infra/helm/mini-omnichannel/values-local.yaml --namespace omnichannel --create-namespace
```
