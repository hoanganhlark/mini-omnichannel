output "aws_region" {
  description = "Configured AWS region."
  value       = var.aws_region
}

output "name_prefix" {
  description = "Shared prefix for resource names in later phases."
  value       = local.name_prefix
}

output "common_tags" {
  description = "Shared tags applied to AWS resources."
  value       = local.common_tags
}

output "vpc_id" {
  description = "ID of the learning VPC."
  value       = aws_vpc.main.id
}

output "public_subnet_ids" {
  description = "IDs of public subnets routed to the internet gateway."
  value       = [for subnet in aws_subnet.public : subnet.id]
}

output "private_subnet_ids" {
  description = "IDs of private subnets for internal workloads."
  value       = [for subnet in aws_subnet.private : subnet.id]
}

output "security_group_ids" {
  description = "Security group IDs for later infrastructure phases."
  value = {
    eks         = aws_security_group.eks.id
    rds         = aws_security_group.rds.id
    msk         = aws_security_group.msk.id
    elasticache = aws_security_group.elasticache.id
  }
}

output "ecr_repository_urls" {
  description = "ECR repository URLs for service image pushes and Helm values."
  value = {
    for service, repository in aws_ecr_repository.service : service => repository.repository_url
  }
}

output "eks_cluster_name" {
  description = "Name of the learning EKS cluster."
  value       = aws_eks_cluster.main.name
}

output "eks_cluster_endpoint" {
  description = "Endpoint for the learning EKS cluster API server."
  value       = aws_eks_cluster.main.endpoint
}

output "eks_node_group_name" {
  description = "Name of the single managed EKS node group."
  value       = aws_eks_node_group.main.node_group_name
}

output "rds_endpoint" {
  description = "Private RDS PostgreSQL hostname."
  value       = aws_db_instance.postgres.address
}

output "rds_port" {
  description = "Private RDS PostgreSQL port."
  value       = aws_db_instance.postgres.port
}

output "rds_database_name" {
  description = "Bootstrap database name created by RDS."
  value       = aws_db_instance.postgres.db_name
}

output "msk_bootstrap_brokers" {
  description = "Plaintext MSK bootstrap broker list for KAFKA_BOOTSTRAP_SERVERS."
  value       = aws_msk_cluster.main.bootstrap_brokers
}

output "redis_primary_endpoint" {
  description = "Private ElastiCache Redis primary endpoint hostname."
  value       = aws_elasticache_replication_group.redis.primary_endpoint_address
}

output "redis_port" {
  description = "Private ElastiCache Redis port."
  value       = aws_elasticache_replication_group.redis.port
}

output "cloudwatch_application_log_group_name" {
  description = "CloudWatch log group receiving application container logs."
  value       = aws_cloudwatch_log_group.eks_application.name
}
