# Mini Omnichannel Operations Guide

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

## Local Runtime

The local Kubernetes deployment runs only the Spring Boot apps:

```text
order-service
stock-service
notification-service
```

Shared infrastructure still runs with Docker Compose:

```text
postgres       localhost:5436
kafka          localhost:9092, host.docker.internal:9093
redis          localhost:6379
elasticsearch  http://localhost:9200
keycloak       http://localhost:8088
```

## Start Infrastructure

```powershell
docker compose up -d postgres kafka redis elasticsearch keycloak
```

Optional UI tools:

```powershell
docker compose up -d kafka-ui redis-insight kibana
```

Useful UI URLs:

```text
kafka-ui       http://localhost:8085
redis-insight  http://localhost:5540
kibana         http://localhost:5601
keycloak       http://localhost:8088
```

## Build Local App Images

```powershell
docker build -f service/order-service/Dockerfile -t mini-omnichannel/order-service:local service
docker build -f service/stock-service/Dockerfile -t mini-omnichannel/stock-service:local service
docker build -f service/notification-service/Dockerfile -t mini-omnichannel/notification-service:local service
```

## Deploy Apps With Helm

```powershell
helm upgrade --install mini-omnichannel infra/helm/mini-omnichannel `
  -f infra/helm/mini-omnichannel/values-local.yaml `
  --namespace omnichannel --create-namespace
```

Wait for rollout:

```powershell
kubectl -n omnichannel rollout status deployment/order-service
kubectl -n omnichannel rollout status deployment/stock-service
kubectl -n omnichannel rollout status deployment/notification-service
```

Check status:

```powershell
kubectl -n omnichannel get pods
kubectl -n omnichannel get svc
kubectl -n omnichannel get ingress
```

## Ingress Access

Local ingress uses Traefik. On this machine, IIS owns port `80`, so expose Traefik on `8080`:

```powershell
kubectl -n kube-system expose deployment traefik --name=traefik-web-alt --type=LoadBalancer --port=8080 --target-port=web
```

If the service already exists, this command can be skipped. Check it with:

```powershell
kubectl -n kube-system get svc traefik-web-alt
```

Add these entries to `C:\Windows\System32\drivers\etc\hosts`:

```text
127.0.0.1 mini-omnichannel.local
127.0.0.1 order.mini-omnichannel.local
127.0.0.1 stock.mini-omnichannel.local
127.0.0.1 notification.mini-omnichannel.local
```

Flush DNS after changing the hosts file:

```powershell
ipconfig /flushdns
```

Swagger UI:

```text
http://order.mini-omnichannel.local:8080/swagger-ui/index.html
http://stock.mini-omnichannel.local:8080/swagger-ui/index.html
http://notification.mini-omnichannel.local:8080/swagger-ui/index.html
```

API routes:

```text
http://mini-omnichannel.local:8080/api/orders
http://mini-omnichannel.local:8080/api/stocks
http://mini-omnichannel.local:8080/api/notifications
```

## Verify

DNS:

```powershell
ping mini-omnichannel.local
ping order.mini-omnichannel.local
```

App health:

```powershell
Invoke-RestMethod http://order.mini-omnichannel.local:8080/actuator/health
Invoke-RestMethod http://stock.mini-omnichannel.local:8080/actuator/health
Invoke-RestMethod http://notification.mini-omnichannel.local:8080/actuator/health
```

Platform health:

```powershell
docker compose exec postgres pg_isready -U postgres -d postgres
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9092 --list
docker compose exec redis redis-cli ping
Invoke-RestMethod http://localhost:9200/_cluster/health
Invoke-RestMethod http://localhost:8088/realms/mini-omnichannel/.well-known/openid-configuration
```

## Logs

Docker Compose:

```powershell
docker compose ps
docker compose logs --tail=200 postgres
docker compose logs --tail=200 kafka
docker compose logs --tail=200 keycloak
```

Kubernetes apps:

```powershell
kubectl -n omnichannel logs -f deployment/order-service
kubectl -n omnichannel logs -f deployment/stock-service
kubectl -n omnichannel logs -f deployment/notification-service
```

Find errors:

```powershell
kubectl -n omnichannel logs deployment/order-service | Select-String -Pattern "ERROR|Exception|WARN"
```

## Restart

Restart infrastructure:

```powershell
docker compose restart postgres kafka redis elasticsearch keycloak
```

Restart apps:

```powershell
kubectl -n omnichannel rollout restart deployment/order-service
kubectl -n omnichannel rollout restart deployment/stock-service
kubectl -n omnichannel rollout restart deployment/notification-service
```

## Scale Apps

Scale `order-service` to 5 pods:

```powershell
kubectl -n omnichannel scale deployment/order-service --replicas=5
kubectl -n omnichannel rollout status deployment/order-service
kubectl -n omnichannel get pods -l app=order-service
```

Watch scaling progress:

```powershell
kubectl -n omnichannel get pods -l app=order-service --watch
kubectl -n omnichannel get deployment order-service --watch
```

Scale back to 1 pod:

```powershell
kubectl -n omnichannel scale deployment/order-service --replicas=1
```

Manual scaling can be overwritten by a later Helm upgrade. For a persistent replica count, update `replicaCount` in `infra/helm/mini-omnichannel/values-local.yaml`.

## Stop

Stop infrastructure but keep data:

```powershell
docker compose stop
```

Uninstall apps:

```powershell
helm uninstall mini-omnichannel -n omnichannel
```

Reset local Docker data only when intentional:

```powershell
docker compose down -v
```

## Troubleshooting

Pods not running:

```powershell
kubectl -n omnichannel get pods
kubectl -n omnichannel describe pod <pod-name>
kubectl -n omnichannel logs <pod-name> --previous
kubectl -n omnichannel get events --sort-by=.lastTimestamp
```

Ingress returns IIS `404`:

```text
Use :8080 in the URL. Port 80 is handled by Microsoft IIS on this machine.
```

Ingress host does not resolve:

```powershell
ipconfig /flushdns
ping mini-omnichannel.local
```

Application cannot reach Kafka:

```powershell
docker compose ps kafka
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:9092 --list
kubectl -n omnichannel get configmap order-service-config -o yaml
```

Expected local Kafka setting:

```text
KAFKA_BOOTSTRAP_SERVERS=host.docker.internal:9093
```

Recreate apps cleanly:

```powershell
helm uninstall mini-omnichannel -n omnichannel
helm upgrade --install mini-omnichannel infra/helm/mini-omnichannel `
  -f infra/helm/mini-omnichannel/values-local.yaml `
  --namespace omnichannel --create-namespace
```
