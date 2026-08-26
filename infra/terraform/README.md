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
