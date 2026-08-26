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
