variable "aws_region" {
  description = "AWS region used for the EC2 Docker Compose deployment."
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

variable "instance_type" {
  description = "EC2 instance type for the Docker Compose host."
  type        = string
  default     = "t3.large"
}

variable "root_volume_size" {
  description = "Root EBS volume size in GiB."
  type        = number
  default     = 60

  validation {
    condition     = var.root_volume_size >= 40
    error_message = "root_volume_size must be at least 40 GiB for this Docker Compose stack."
  }
}

variable "allowed_ssh_cidr" {
  description = "CIDR block allowed to SSH to the EC2 instance. Use your public IP with /32."
  type        = string
}

variable "allowed_app_cidr" {
  description = "CIDR block allowed to reach the public app gateway on port 8080."
  type        = string
}

variable "public_key" {
  description = "Inline SSH public key material for the EC2 key pair. Leave empty when using public_key_path."
  type        = string
  default     = ""
}

variable "public_key_path" {
  description = "Local path to an SSH public key file for the EC2 key pair. Leave empty when using public_key."
  type        = string
  default     = ""
}

variable "deploy_path" {
  description = "Directory prepared on the EC2 instance for application deployment."
  type        = string
  default     = "/opt/mini-omnichannel"
}
