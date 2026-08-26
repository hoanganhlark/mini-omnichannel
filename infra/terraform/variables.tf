variable "aws_region" {
  description = "AWS region used for the temporary learning environment."
  type        = string
  default     = "ap-southeast-1"
}

variable "project_name" {
  description = "Project name used for AWS resource names and tags."
  type        = string
  default     = "mini-omnichannel"
}

variable "environment" {
  description = "Environment name used for AWS resource names and tags."
  type        = string
  default     = "dev"
}

variable "vpc_cidr" {
  description = "CIDR block for the learning VPC."
  type        = string
  default     = "10.0.0.0/16"
}

variable "availability_zones" {
  description = "Two availability zones used by public and private subnets."
  type        = list(string)
  default     = ["ap-southeast-1a", "ap-southeast-1b"]

  validation {
    condition     = length(var.availability_zones) == 2
    error_message = "Exactly two availability zones are required for this learning environment."
  }
}

variable "public_subnet_cidrs" {
  description = "CIDR blocks for the two public subnets."
  type        = list(string)
  default     = ["10.0.0.0/24", "10.0.1.0/24"]

  validation {
    condition     = length(var.public_subnet_cidrs) == 2
    error_message = "Exactly two public subnet CIDR blocks are required."
  }
}

variable "private_subnet_cidrs" {
  description = "CIDR blocks for the two private subnets."
  type        = list(string)
  default     = ["10.0.10.0/24", "10.0.11.0/24"]

  validation {
    condition     = length(var.private_subnet_cidrs) == 2
    error_message = "Exactly two private subnet CIDR blocks are required."
  }
}

variable "enable_nat_gateway" {
  description = "Create a single NAT Gateway for private subnet outbound internet access. Keep false by default to control learning environment cost."
  type        = bool
  default     = false
}

variable "ecr_force_delete" {
  description = "Allow Terraform destroy to delete ECR repositories that still contain images in this learning environment."
  type        = bool
  default     = true
}

variable "eks_cluster_version" {
  description = "Kubernetes version for the learning EKS cluster. Use a standard-support version to avoid extended-support charges."
  type        = string
  default     = "1.34"
}

variable "eks_node_instance_types" {
  description = "Instance types for the single managed EKS node group."
  type        = list(string)
  default     = ["t3.small"]
}

variable "eks_node_desired_size" {
  description = "Desired number of worker nodes for the learning EKS node group."
  type        = number
  default     = 2
}

variable "eks_node_min_size" {
  description = "Minimum number of worker nodes for the learning EKS node group."
  type        = number
  default     = 1
}

variable "eks_node_max_size" {
  description = "Maximum number of worker nodes for the learning EKS node group."
  type        = number
  default     = 2
}

variable "rds_engine_version" {
  description = "PostgreSQL engine version for the learning RDS instance. Leave null to use the AWS default supported minor version in the selected region."
  type        = string
  default     = null
}

variable "rds_instance_class" {
  description = "Small RDS instance class for temporary learning use."
  type        = string
  default     = "db.t4g.micro"
}

variable "rds_allocated_storage" {
  description = "Initial allocated storage in GiB for PostgreSQL."
  type        = number
  default     = 20
}

variable "rds_max_allocated_storage" {
  description = "Storage autoscaling cap in GiB for PostgreSQL."
  type        = number
  default     = 25
}

variable "rds_database_name" {
  description = "Initial PostgreSQL database created by RDS. Service databases are created separately from this bootstrap database."
  type        = string
  default     = "miniomnichannel"
}

variable "rds_master_username" {
  description = "Master username for the learning RDS instance."
  type        = string
  default     = "omniadmin"
}

variable "rds_master_password" {
  description = "Master password for the learning RDS instance. Provide through terraform.tfvars or TF_VAR_rds_master_password; do not commit it."
  type        = string
  sensitive   = true
}

variable "msk_kafka_version" {
  description = "Kafka version for the learning MSK cluster."
  type        = string
  default     = "3.6.0"
}

variable "msk_broker_instance_type" {
  description = "Small broker instance type for the learning MSK cluster."
  type        = string
  default     = "kafka.t3.small"
}

variable "msk_broker_volume_size" {
  description = "EBS volume size in GiB for each MSK broker."
  type        = number
  default     = 20
}

variable "redis_engine_version" {
  description = "Redis engine version for ElastiCache."
  type        = string
  default     = "7.1"
}

variable "redis_node_type" {
  description = "Small cache node type for temporary learning use."
  type        = string
  default     = "cache.t4g.micro"
}

variable "cloudwatch_application_log_retention_days" {
  description = "Retention in days for EKS application container logs."
  type        = number
  default     = 7
}

variable "fluent_bit_image" {
  description = "Fluent Bit image used to ship omnichannel namespace container logs to CloudWatch."
  type        = string
  default     = "public.ecr.aws/aws-observability/aws-for-fluent-bit:stable"
}
