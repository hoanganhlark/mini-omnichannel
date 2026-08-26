Below is the safest step-by-step path from "Terraform applied" to "AWS testable".

**1. Install Tools**
Install these locally if missing:

```powershell
terraform version
aws --version
kubectl version --client
helm version
docker version
```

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
Do not commit this. Prefer an environment variable over `terraform.tfvars` for real credentials:

```powershell
$env:TF_VAR_rds_master_password = "your-strong-password"
```

If a local `infra/terraform/terraform.tfvars` contains a real password, keep it uncommitted.

**5. Review AWS Cost Before Apply**
This stack creates paid resources: EKS, EC2 nodes, RDS, MSK, ElastiCache, CloudWatch logs, and possibly ALB later.

Run from `infra/terraform`:

```powershell
terraform plan
```

Read the plan carefully. If it looks acceptable:

```powershell
terraform apply
```

**6. Configure kubectl**
If you are already inside `infra/terraform`, use:

```powershell
$region = terraform output -raw aws_region
$clusterName = terraform output -raw eks_cluster_name

aws eks update-kubeconfig --region $region --name $clusterName
kubectl config current-context
kubectl get nodes
kubectl get namespace omnichannel
```

If you are running from repo root, add `-chdir=infra/terraform`:

```powershell
$region = terraform -chdir=infra/terraform output -raw aws_region
$clusterName = terraform -chdir=infra/terraform output -raw eks_cluster_name

aws eks update-kubeconfig --region $region --name $clusterName
kubectl get nodes
kubectl get namespace omnichannel
```

Do not use `terraform -chdir=infra/terraform ...` while already inside `infra/terraform`, because Terraform will look for `infra/terraform/infra/terraform`.

**7. CloudShell EKS Access Troubleshooting**
If your company network blocks `kubectl` with a connection reset, use AWS CloudShell.

In CloudShell:

```bash
aws eks update-kubeconfig \
  --region ap-southeast-1 \
  --name mini-omnichannel-dev-eks

kubectl get nodes
```

If CloudShell shows `the server has asked for the client to provide credentials`, the cluster is reachable but your CloudShell IAM principal lacks Kubernetes access.

First check the identity:

```bash
aws sts get-caller-identity
```

If the cluster still uses the old `CONFIG_MAP` authentication mode, switch it to access-entry compatible mode:

```bash
aws eks update-cluster-config \
  --region ap-southeast-1 \
  --name mini-omnichannel-dev-eks \
  --access-config authenticationMode=API_AND_CONFIG_MAP

aws eks wait cluster-active \
  --region ap-southeast-1 \
  --name mini-omnichannel-dev-eks
```

Then grant the current principal access. Replace the principal ARN if `aws sts get-caller-identity` returns a different ARN:

```bash
aws eks create-access-entry \
  --region ap-southeast-1 \
  --cluster-name mini-omnichannel-dev-eks \
  --principal-arn arn:aws:iam::243772032668:root

aws eks associate-access-policy \
  --region ap-southeast-1 \
  --cluster-name mini-omnichannel-dev-eks \
  --principal-arn arn:aws:iam::243772032668:root \
  --policy-arn arn:aws:eks::aws:cluster-access-policy/AmazonEKSClusterAdminPolicy \
  --access-scope type=cluster
```

Wait 10-30 seconds, then retry:

```bash
kubectl get nodes
kubectl get namespace omnichannel
```

For real team usage, create an IAM user or role for deployment and grant that principal access instead of using the AWS root principal.

**8. Create Service Databases**
RDS is private in this Terraform stack, so do not try to connect from your laptop unless you have VPC access. The simplest safe path is a temporary PostgreSQL client pod inside EKS.

From a shell where `kubectl get nodes` works:

```bash
RDS_ENDPOINT=$(terraform output -raw rds_endpoint)
```

If running this from CloudShell without the Terraform files, use the output value directly:

```bash
RDS_ENDPOINT="mini-omnichannel-dev-postgres.c3aggsa4ucun.ap-southeast-1.rds.amazonaws.com"
```

Create a temporary client pod:

```bash
kubectl -n omnichannel run psql-client \
  --image=postgres:16-alpine \
  --restart=Never \
  -- sleep 3600

kubectl -n omnichannel wait --for=condition=Ready pod/psql-client --timeout=120s
```

Connect to RDS:

```bash
kubectl -n omnichannel exec -it psql-client -- \
  psql -h "$RDS_ENDPOINT" \
  -U omniadmin \
  -d miniomnichannel
```

Enter the RDS master password, then run:

```sql
CREATE DATABASE "sc-order";
CREATE DATABASE "sc-stock";
CREATE DATABASE "sc-notification";
```

Verify:

```sql
\l
```

Exit with:

```sql
\q
```

Clean up:

```bash
kubectl -n omnichannel delete pod psql-client
```

**9. Push Docker Images to ECR**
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

If ECR login fails with `400 Bad Request`, first confirm AWS returns a token:

```powershell
$password = aws ecr get-login-password --region ap-southeast-1
$LASTEXITCODE
$password.Length
aws ecr describe-repositories --region ap-southeast-1
```

Then try login without the pipeline:

```powershell
docker logout 243772032668.dkr.ecr.ap-southeast-1.amazonaws.com
$password | docker login --username AWS --password-stdin 243772032668.dkr.ecr.ap-southeast-1.amazonaws.com
```

If AWS CLI works but Docker still returns `400 Bad Request`, check Docker Desktop proxy/network settings or try from a non-company network. This usually means Docker daemon traffic to ECR is being handled differently than PowerShell AWS CLI traffic.

**10. Update Helm AWS Values**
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

Map the values like this:

```yaml
DB_URL: jdbc:postgresql://<rds_endpoint>:5432/sc-order
KAFKA_BOOTSTRAP_SERVERS: <msk_bootstrap_brokers>
REDIS_HOST: <redis_primary_endpoint>
```

Use the ECR repository URLs for each service image repository.

You also need real JWT/Keycloak URLs. If you do not have Keycloak deployed publicly, the services may fail security-related startup or auth testing.

**11. Create Kubernetes DB Secrets**

```powershell
kubectl -n omnichannel create secret generic order-service-db-secret --from-literal=DB_USERNAME=omniadmin --from-literal=DB_PASSWORD="your-strong-password"

kubectl -n omnichannel create secret generic stock-service-db-secret --from-literal=DB_USERNAME=omniadmin --from-literal=DB_PASSWORD="your-strong-password"

kubectl -n omnichannel create secret generic notification-service-db-secret --from-literal=DB_USERNAME=omniadmin --from-literal=DB_PASSWORD="your-strong-password"
```

If you rerun this after secrets already exist, use:

```powershell
kubectl -n omnichannel delete secret order-service-db-secret stock-service-db-secret notification-service-db-secret
```

Then recreate them.

**12. Deploy Apps**
From repo root:

```powershell
helm lint infra/helm/mini-omnichannel -f infra/helm/mini-omnichannel/values-aws.yaml

helm upgrade --install mini-omnichannel infra/helm/mini-omnichannel -f infra/helm/mini-omnichannel/values-aws.yaml --namespace omnichannel

kubectl -n omnichannel get pods
kubectl -n omnichannel logs deploy/order-service
```

**13. Important: ALB Ingress Prerequisite**
Before public endpoint testing, you need AWS Load Balancer Controller installed. The repo currently creates the `Ingress`, but not the controller.

Until that controller exists, this may stay pending:

```powershell
kubectl -n omnichannel get ingress
```

**14. Check CloudWatch Logs**

```powershell
kubectl -n amazon-cloudwatch get pods
kubectl -n amazon-cloudwatch logs daemonset/fluent-bit

$logGroup = terraform -chdir=infra/terraform output -raw cloudwatch_application_log_group_name
aws logs describe-log-streams --region ap-southeast-1 --log-group-name $logGroup
```

If you are already inside `infra/terraform`, use:

```powershell
$logGroup = terraform output -raw cloudwatch_application_log_group_name
```

**15. Test Endpoint**
After ALB is active:

```powershell
$hostName = kubectl -n omnichannel get ingress mini-omnichannel -o jsonpath="{.status.loadBalancer.ingress[0].hostname}"

Invoke-RestMethod -Method Post -Uri "http://$hostName/api/orders" -ContentType "application/json" -Body '{"items":[{"productCode":"IPHONE-15","quantity":1,"unitPrice":800}]}'
```

**16. Destroy When Done**
Do not leave this running.

From `infra/terraform`:

```powershell
terraform plan -destroy
terraform destroy
```

The biggest blockers to watch are EKS access from company networks, EKS authentication for CloudShell, Docker Desktop/ECR proxy issues, and the missing AWS Load Balancer Controller for public ingress.
