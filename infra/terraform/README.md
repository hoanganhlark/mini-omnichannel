# Terraform Infrastructure

## Phase 23 Networking

This stack creates a cost-conscious AWS learning network:

- One VPC using `var.vpc_cidr`.
- Two public subnets and two private subnets across two availability zones.
- One internet gateway and a public route table with `0.0.0.0/0` routed through it.
- A private route table without outbound internet by default.
- Separate security groups for EKS, RDS, MSK, and ElastiCache.

NAT Gateway is disabled by default through `enable_nat_gateway = false` because it has an hourly and data processing cost. Private workloads commonly need outbound connectivity to reach package registries, container registries, operating system updates, AWS APIs, or external dependencies. For this learning project, enable NAT only for a short exercise, test it, then destroy it immediately afterward.

## Phase 24 ECR

Terraform creates one private ECR repository per deployable service:

- `mini-omnichannel-order`
- `mini-omnichannel-stock`
- `mini-omnichannel-notification`

After `terraform apply`, use the `ecr_repository_urls` output to tag and push images. The build context is the shared `service` directory because each Dockerfile copies shared Maven modules.

```powershell
$region = "ap-southeast-1"
$accountId = aws sts get-caller-identity --query Account --output text
$registry = "$accountId.dkr.ecr.$region.amazonaws.com"
$tag = "0.0.1"

aws ecr get-login-password --region $region | docker login --username AWS --password-stdin $registry

docker build -f service/order-service/Dockerfile -t mini-omnichannel-order:$tag service
docker build -f service/stock-service/Dockerfile -t mini-omnichannel-stock:$tag service
docker build -f service/notification-service/Dockerfile -t mini-omnichannel-notification:$tag service

docker tag mini-omnichannel-order:$tag "$registry/mini-omnichannel-order:$tag"
docker tag mini-omnichannel-stock:$tag "$registry/mini-omnichannel-stock:$tag"
docker tag mini-omnichannel-notification:$tag "$registry/mini-omnichannel-notification:$tag"

docker push "$registry/mini-omnichannel-order:$tag"
docker push "$registry/mini-omnichannel-stock:$tag"
docker push "$registry/mini-omnichannel-notification:$tag"

aws ecr describe-images --region $region --repository-name mini-omnichannel-order
aws ecr describe-images --region $region --repository-name mini-omnichannel-stock
aws ecr describe-images --region $region --repository-name mini-omnichannel-notification
```

## Phase 25 EKS

Terraform creates a small EKS cluster, one managed node group, and the `omnichannel` namespace. To keep the learning environment cost-conscious, the node group is intentionally minimal and should not be left running when it is not being used. The default Kubernetes version uses standard EKS support to avoid extended-support charges.

Because NAT Gateway is disabled by default, worker nodes are placed in public subnets unless `enable_nat_gateway = true`. If NAT is enabled for an exercise, nodes move to private subnets and can still pull images from ECR through outbound NAT.

Configure local `kubectl` access after `terraform apply`:

```powershell
$region = terraform output -raw aws_region
$clusterName = terraform output -raw eks_cluster_name

aws eks update-kubeconfig --region $region --name $clusterName
kubectl get nodes
kubectl get namespace omnichannel
```

When finished with the exercise, scale down or destroy the cluster to avoid ongoing EKS and EC2 charges.

## Phase 26 RDS PostgreSQL

Terraform creates one private PostgreSQL RDS instance in the private subnets. It is not publicly accessible and only accepts PostgreSQL traffic from the EKS workload security group.

Provide the master password outside Git:

```powershell
$env:TF_VAR_rds_master_password = "<password>"
terraform -chdir=infra/terraform apply
```

RDS creates the bootstrap database from `rds_database_name`. For the service databases, connect from inside the VPC or a temporary admin path and run:

```powershell
psql -h $(terraform -chdir=infra/terraform output -raw rds_endpoint) -U omniadmin -d miniomnichannel -f docs/setup/aws-create-service-databases.sql
```

The application Helm values use separate database names:

- `sc-order`
- `sc-stock`
- `sc-notification`

## Phase 27 MSK

Terraform creates a minimal two-broker MSK cluster in private subnets. The cluster uses plaintext broker endpoints because the current Spring Boot services are configured for simple learning connectivity.

Use this output for `KAFKA_BOOTSTRAP_SERVERS`:

```powershell
terraform -chdir=infra/terraform output -raw msk_bootstrap_brokers
```

After deploying the services, create an order and verify the Kafka flow through application logs:

```powershell
kubectl -n omnichannel logs deploy/order-service
kubectl -n omnichannel logs deploy/stock-service
kubectl -n omnichannel logs deploy/notification-service
```

## Phase 28 ElastiCache

Terraform creates a single-node private Redis replication group. Use these outputs for the stock-service Redis configuration:

```powershell
terraform -chdir=infra/terraform output -raw redis_primary_endpoint
terraform -chdir=infra/terraform output -raw redis_port
```

## Phases 29-30 Deploy and External Access

Update `infra/helm/mini-omnichannel/values-aws.yaml` with the Terraform outputs, pushed ECR image tags, and identity provider URLs. Then deploy:

```powershell
helm upgrade --install mini-omnichannel infra/helm/mini-omnichannel -f infra/helm/mini-omnichannel/values-aws.yaml --namespace omnichannel
kubectl -n omnichannel get pods
kubectl -n omnichannel get ingress
```

The AWS values expose only `order-service` through an ALB ingress. Use the assigned ingress hostname to test `POST /api/orders` from your computer.

## Phase 31 CloudWatch

Terraform creates a CloudWatch application log group and deploys Fluent Bit in the `amazon-cloudwatch` namespace. Fluent Bit tails containers from the `omnichannel` namespace and publishes them to:

```powershell
terraform -chdir=infra/terraform output -raw cloudwatch_application_log_group_name
```

Verify the log collector:

```powershell
kubectl -n amazon-cloudwatch get pods
kubectl -n amazon-cloudwatch logs daemonset/fluent-bit
aws logs describe-log-streams --region $(terraform -chdir=infra/terraform output -raw aws_region) --log-group-name $(terraform -chdir=infra/terraform output -raw cloudwatch_application_log_group_name)
```

To trace an order, create an order through the public endpoint and search CloudWatch for the returned `orderNumber`:

```powershell
$region = terraform -chdir=infra/terraform output -raw aws_region
$logGroup = terraform -chdir=infra/terraform output -raw cloudwatch_application_log_group_name
aws logs filter-log-events --region $region --log-group-name $logGroup --filter-pattern '"ORD-"'
```

Troubleshooting exercise:

1. Temporarily set one service `DB_URL` in `infra/helm/mini-omnichannel/values-aws.yaml` to an invalid host.
2. Run `helm upgrade --install mini-omnichannel infra/helm/mini-omnichannel -f infra/helm/mini-omnichannel/values-aws.yaml --namespace omnichannel`.
3. Observe `kubectl -n omnichannel get pods`, `kubectl -n omnichannel describe pod <pod>`, and CloudWatch logs for datasource connection failures.
4. Restore the correct RDS endpoint and upgrade the release again.
