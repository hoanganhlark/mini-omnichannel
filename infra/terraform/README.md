# Terraform Infrastructure

## Phase 23 Networking

This stack creates a cost-conscious AWS learning network:

- One VPC using `var.vpc_cidr`.
- Two public subnets and two private subnets across two availability zones.
- One internet gateway and a public route table with `0.0.0.0/0` routed through it.
- A private route table without outbound internet by default.
- Separate security groups for EKS, RDS, MSK, and ElastiCache.

NAT Gateway is disabled by default through `enable_nat_gateway = false` because it has an hourly and data processing cost. Private workloads commonly need outbound connectivity to reach package registries, container registries, operating system updates, AWS APIs, or external dependencies. For this learning project, enable NAT only for a short exercise, test it, then destroy it immediately afterward.
