# EC2 GitHub Actions Terraform Deployment Plan

This plan adds an independent EC2 deployment path without moving or changing the existing Terraform stack in `infra/terraform`.

## Goal

Deploy the current `mini-omnichannel` Docker Compose stack to a single EC2 instance and automate application deployment with GitHub Actions.

```text
GitHub push to main
  -> GitHub Actions
  -> SSH to EC2
  -> git pull
  -> docker compose up -d --build
  -> health check
```

## Current Project Fit

The repository already contains the pieces needed for an EC2 Docker Compose deployment:

- Multi-module Maven Spring Boot project in `service/`
- Three deployable services:
  - `order-service`
  - `stock-service`
  - `notification-service`
- Dockerfiles for each service
- Full local runtime in `docker-compose.yml`
- Nginx gateway in `infra/nginx/nginx.conf`
- Supporting containers:
  - PostgreSQL
  - Kafka
  - Redis
  - Elasticsearch
  - Keycloak

The current Terraform directory, `infra/terraform`, is oriented toward AWS managed infrastructure such as EKS, RDS, MSK, ElastiCache, ECR, and CloudWatch. Keep it unchanged.

## Recommended Directory Structure

Add a new independent Terraform stack:

```text
infra/
  terraform/              # existing stack, unchanged
  terraform-ec2/          # new EC2 + Docker Compose stack
    providers.tf
    variables.tf
    main.tf
    outputs.tf
    user-data.sh
    terraform.tfvars.example
```

Later, after both paths are stable, the infrastructure can be reorganized into environments and modules. Do not do that now.

## Target Architecture

```text
Internet
  -> EC2 Elastic IP
  -> Security Group
  -> Docker Compose
     -> nginx :8080
        -> order-service :8090
        -> stock-service :8091
        -> notification-service :8092
     -> postgres
     -> kafka
     -> redis
     -> elasticsearch
     -> keycloak
```

Public entrypoint:

```text
http://EC2_PUBLIC_IP:8080
```

Health endpoint:

```text
http://EC2_PUBLIC_IP:8080/health
```

## Responsibility Split

Terraform manages infrastructure:

- EC2 instance
- Security group
- Elastic IP
- SSH key pair reference
- IAM role and instance profile
- Instance bootstrap through `user-data.sh`

GitHub Actions manages application release:

- Checkout or pull latest source
- Build Docker images
- Restart Docker Compose services
- Run deployment health check

Terraform should not run for every application deployment.

## EC2 Instance Plan

Recommended first instance:

```text
AMI: Ubuntu 24.04 LTS
Instance type: t3.large or t3a.large
Disk: 40-80 GB gp3
SSH user: ubuntu
Deployment path: /opt/mini-omnichannel
```

Avoid very small instances. This stack runs Kafka, Elasticsearch, Keycloak, PostgreSQL, Redis, Nginx, and three Spring Boot services.

Minimum practical size:

```text
t3.large
2 vCPU
8 GB RAM
```

## Security Group Plan

Inbound rules:

```text
22     from your IP only
8080   from your IP for testing, optionally public later
80     optional later, for standard HTTP
443    optional later, for HTTPS
```

Do not publicly expose these ports:

```text
5436 PostgreSQL
9092 Kafka
9093 Kafka
9200 Elasticsearch
5601 Kibana
8085 Kafka UI
5540 Redis Insight
8088 Keycloak
```

Outbound:

```text
Allow all
```

Outbound access is needed for package installs, Docker image pulls, GitHub access, Maven downloads, and Docker builds.

## Terraform Stack Plan

### `providers.tf`

Configure:

- AWS provider
- Region variable

### `variables.tf`

Define:

```text
aws_region
project_name
environment
instance_type
root_volume_size
allowed_ssh_cidr
allowed_app_cidr
public_key_path or public_key
deploy_path
```

### `main.tf`

Create:

- Latest Ubuntu AMI data source
- VPC selection, either default VPC for first version or custom VPC later
- Security group
- AWS key pair
- IAM role
- IAM instance profile
- EC2 instance
- Elastic IP
- Elastic IP association

Recommended first version: use the default VPC to reduce moving parts.

### `user-data.sh`

Install and configure:

```text
docker
docker compose plugin
git
curl
unzip
```

Also:

```text
enable Docker service
add ubuntu user to docker group
create /opt/mini-omnichannel
set ownership to ubuntu:ubuntu
```

### `outputs.tf`

Output:

```text
ec2_public_ip
ec2_public_dns
ssh_command
app_url
health_url
public_auth_issuer_uri
public_auth_token_url
compose_env
deploy_path
```

### `terraform.tfvars.example`

Provide safe placeholder values:

```hcl
aws_region       = "ap-southeast-1"
project_name     = "mini-omnichannel"
environment      = "dev"
instance_type    = "t3.large"
root_volume_size = 60
allowed_ssh_cidr = "YOUR_PUBLIC_IP/32"
allowed_app_cidr = "YOUR_PUBLIC_IP/32"
deploy_path      = "/opt/mini-omnichannel"
public_key       = "ssh-ed25519 AAAA..."
```

## SSH Key Plan

Generate a dedicated key for GitHub Actions deployment:

```bash
ssh-keygen -t ed25519 -C "github-actions-mini-omnichannel" -f mini-omnichannel-github-actions
```

Use:

```text
mini-omnichannel-github-actions.pub  -> Terraform AWS key pair public key
mini-omnichannel-github-actions      -> GitHub secret EC2_SSH_KEY
```

Do not commit the private key.

## GitHub Secrets

Add these repository secrets:

```text
EC2_HOST
EC2_PORT
EC2_USER
EC2_SSH_KEY
EC2_DEPLOY_PATH
```

Example:

```text
EC2_HOST=<terraform ec2_public_ip output>
EC2_PORT=22
EC2_USER=ubuntu
EC2_DEPLOY_PATH=/opt/mini-omnichannel
```

## GitHub Actions Workflow Plan

Add:

```text
.github/workflows/deploy-ec2.yml
```

Workflow behavior:

```text
on push to main

1. Checkout source
2. Run Maven compile or tests
3. SSH to EC2
4. Clone repo if missing
5. Fetch latest source
6. Checkout main
7. Pull latest changes
8. Run docker compose up -d --build
9. Remove unused Docker build cache/images if needed
10. Check http://localhost:8080/health
```

Recommended first validation command:

```bash
cd service
mvn -q -DskipTests compile
```

Full tests can be enabled later once the CI runtime and dependencies are stable.

## Application Configuration Plan

The current `docker-compose.yml` is useful for local development. For EC2, add a production override file later:

```text
docker-compose.prod.yml
```

Deployment command:

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build
```

Recommended production overrides:

- Strong PostgreSQL password
- Strong Keycloak admin password
- EC2/domain-aware `JWT_ISSUER_URI`
- EC2/domain-aware `JWT_TOKEN_URL`
- Nginx forwarded port updates
- Reduced public port exposure
- Optional memory limits for Java, Kafka, and Elasticsearch

Move secrets into an `.env` file on EC2:

```text
POSTGRES_PASSWORD=...
KEYCLOAK_ADMIN_PASSWORD=...
```

Do not commit production `.env` files.

For the EC2 Docker Compose deployment, write the Terraform-generated public auth values into the deployment `.env` file:

```bash
terraform -chdir=infra/terraform-ec2 output -raw compose_env
```

Example `.env` entries:

```text
JWT_ISSUER_URI=http://EC2_PUBLIC_IP:8080/auth/realms/mini-omnichannel
JWT_TOKEN_URL=/auth/realms/mini-omnichannel/protocol/openid-connect/token
```

`JWT_ISSUER_URI` must exactly match the `iss` claim in tokens issued by Keycloak.

## Deployment Phases

## Phase 1: Terraform EC2 Foundation

Create `infra/terraform-ec2` with:

- `providers.tf`
- `variables.tf`
- `main.tf`
- `outputs.tf`
- `user-data.sh`
- `terraform.tfvars.example`

Run:

```bash
terraform -chdir=infra/terraform-ec2 init
terraform -chdir=infra/terraform-ec2 plan
terraform -chdir=infra/terraform-ec2 apply
```

Verify:

```bash
ssh ubuntu@<EC2_PUBLIC_IP>
docker version
docker compose version
git --version
```

## Phase 2: Manual Deployment Test

SSH into EC2:

```bash
ssh ubuntu@<EC2_PUBLIC_IP>
```

Clone the repository:

```bash
sudo mkdir -p /opt/mini-omnichannel
sudo chown ubuntu:ubuntu /opt/mini-omnichannel
git clone <repo-url> /opt/mini-omnichannel
cd /opt/mini-omnichannel
docker compose up -d --build
```

Verify:

```bash
docker compose ps
curl http://localhost:8080/health
```

From local machine:

```bash
curl http://<EC2_PUBLIC_IP>:8080/health
```

## Phase 3: GitHub Actions Deployment

Add GitHub secrets.

Add `.github/workflows/deploy-ec2.yml`.

Push to `main`.

Verify:

- GitHub Actions workflow succeeds
- EC2 containers are running
- `http://EC2_PUBLIC_IP:8080/health` returns `UP`

## Phase 4: Hardening

After the first deployment works:

- Add `docker-compose.prod.yml`
- Move runtime secrets into EC2 `.env`
- Restrict `8080` to required CIDR or place behind HTTPS
- Add Route53 DNS
- Add Nginx or reverse proxy TLS termination
- Add backup plan for PostgreSQL volume
- Add log rotation
- Add Docker image cleanup
- Consider ECR image push/pull instead of building on EC2

## Phase 5: Optional ECR-Based Deployment

Once SSH-based deployment is stable, improve the pipeline:

```text
GitHub Actions
  -> build images
  -> push to ECR
  -> SSH to EC2
  -> docker compose pull
  -> docker compose up -d
```

This avoids heavy Maven/Docker builds on EC2 and makes deployments more reproducible.

The repository already has Terraform notes for ECR in `infra/terraform`, but the EC2 stack can either:

- reuse those ECR repositories later, or
- create separate ECR repositories in `infra/terraform-ec2`

For the first version, do not add ECR to the EC2 stack.

## Recommended First Milestone

Complete these first:

```text
1. Add infra/terraform-ec2
2. Create EC2 with Docker installed
3. Manually run docker compose up -d --build
4. Confirm http://EC2_PUBLIC_IP:8080/health works
5. Add GitHub Actions SSH deploy
```

Only after that, add production overrides, secrets cleanup, DNS, HTTPS, and ECR.
