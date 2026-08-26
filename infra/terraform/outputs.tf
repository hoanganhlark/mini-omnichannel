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
