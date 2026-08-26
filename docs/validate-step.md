Below is the safest step-by-step path from “Terraform draft exists” to “AWS testable”.

**1. Install Tools**
Install these locally if missing:

```powershell
terraform version
aws --version
kubectl version --client
helm version
docker version
```

You already have `kubectl`, `helm`, and Docker likely. Terraform was missing in my environment, so install Terraform first.

**2. Configure AWS Credentials**
Confirm your AWS identity:

```powershell
aws sts get-caller-identity
```

Set the target region:

```powershell
$env:AWS_REGION = "ap-southeast-1"
```

**3. Validate Terraform**
From repo root:

```powershell
cd infra/terraform
terraform init
terraform fmt
terraform validate
```

If `validate` fails, stop and fix that first.

**4. Provide RDS Password**
Do not commit this.

```powershell
$env:TF_VAR_rds_master_password = "your-strong-password"
```

**5. Review AWS Cost Before Apply**
This stack creates paid resources: EKS, EC2 nodes, RDS, MSK, ElastiCache, CloudWatch logs, possibly ALB later.

Run:

```powershell
terraform plan
```

Read the plan carefully. If it looks acceptable:

```powershell
terraform apply
```

**6. Configure kubectl**
After apply:

```powershell
$region = terraform output -raw aws_region
$clusterName = terraform output -raw eks_cluster_name

aws eks update-kubeconfig --region $region --name $clusterName
kubectl get nodes
kubectl get namespace omnichannel
```

**7. Create Service Databases**
Use the RDS endpoint:

```powershell
terraform output -raw rds_endpoint
```

Run `docs/setup/aws-create-service-databases.sql` from a machine/path that can reach the private RDS endpoint. Because RDS is private, your normal laptop may not reach it directly unless you use a bastion, VPN, SSM tunnel, or temporary admin pod inside EKS.

**8. Push Docker Images to ECR**
From repo root:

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
```

**9. Update Helm AWS Values**
Edit:

```text
infra/helm/mini-omnichannel/values-aws.yaml
```

Replace placeholders using:

```powershell
terraform output ecr_repository_urls
terraform output -raw rds_endpoint
terraform output -raw msk_bootstrap_brokers
terraform output -raw redis_primary_endpoint
```

You also need real JWT/Keycloak URLs. If you do not have Keycloak deployed publicly, the services may fail security-related startup or auth testing.

**10. Create Kubernetes DB Secrets**
```powershell
kubectl -n omnichannel create secret generic order-service-db-secret --from-literal=DB_USERNAME=omniadmin --from-literal=DB_PASSWORD="your-strong-password"

kubectl -n omnichannel create secret generic stock-service-db-secret --from-literal=DB_USERNAME=omniadmin --from-literal=DB_PASSWORD="your-strong-password"

kubectl -n omnichannel create secret generic notification-service-db-secret --from-literal=DB_USERNAME=omniadmin --from-literal=DB_PASSWORD="your-strong-password"
```

**11. Deploy Apps**
```powershell
helm lint ../../infra/helm/mini-omnichannel -f ../../infra/helm/mini-omnichannel/values-aws.yaml
```

From repo root instead:

```powershell
helm upgrade --install mini-omnichannel infra/helm/mini-omnichannel -f infra/helm/mini-omnichannel/values-aws.yaml --namespace omnichannel
kubectl -n omnichannel get pods
kubectl -n omnichannel logs deploy/order-service
```

**12. Important: ALB Ingress Prerequisite**
Before public endpoint testing, you need AWS Load Balancer Controller installed. The repo currently creates the `Ingress`, but not the controller.

Until that controller exists, this may stay pending:

```powershell
kubectl -n omnichannel get ingress
```

**13. Check CloudWatch Logs**
```powershell
kubectl -n amazon-cloudwatch get pods
kubectl -n amazon-cloudwatch logs daemonset/fluent-bit

$logGroup = terraform -chdir=infra/terraform output -raw cloudwatch_application_log_group_name
aws logs describe-log-streams --region ap-southeast-1 --log-group-name $logGroup
```

**14. Test Endpoint**
After ALB is active:

```powershell
$hostName = kubectl -n omnichannel get ingress mini-omnichannel -o jsonpath="{.status.loadBalancer.ingress[0].hostname}"

Invoke-RestMethod -Method Post -Uri "http://$hostName/api/orders" -ContentType "application/json" -Body '{"items":[{"productCode":"IPHONE-15","quantity":1,"unitPrice":800}]}'
```

**15. Destroy When Done**
Do not leave this running.

```powershell
cd infra/terraform
terraform plan -destroy
terraform destroy
```

The two biggest blockers to fix before a smooth test are: install/validate Terraform, and add/install AWS Load Balancer Controller.