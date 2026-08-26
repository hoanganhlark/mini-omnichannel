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
