locals {
  name_prefix = "${var.project_name}-${var.environment}-ec2"

  common_tags = {
    Project     = var.project_name
    Environment = var.environment
    ManagedBy   = "terraform"
    Stack       = "ec2-compose"
  }

  public_key_from_file = trimspace(var.public_key_path) == "" ? "" : trimspace(file(pathexpand(var.public_key_path)))
  public_key_material  = trimspace(var.public_key) != "" ? trimspace(var.public_key) : local.public_key_from_file
  default_subnet_id    = try(sort(data.aws_subnets.default.ids)[0], null)
}

data "aws_ami" "ubuntu" {
  most_recent = true
  owners      = ["099720109477"]

  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }

  filter {
    name   = "architecture"
    values = ["x86_64"]
  }

  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}

data "aws_vpc" "default" {
  default = true
}

data "aws_subnets" "default" {
  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.default.id]
  }
}

resource "aws_security_group" "compose_host" {
  name        = "${local.name_prefix}-sg"
  description = "Security group for the mini-omnichannel EC2 Docker Compose host."
  vpc_id      = data.aws_vpc.default.id

  ingress {
    description = "SSH"
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = [var.allowed_ssh_cidr]
  }

  ingress {
    description = "Nginx application gateway"
    from_port   = 8080
    to_port     = 8080
    protocol    = "tcp"
    cidr_blocks = [var.allowed_app_cidr]
  }

  egress {
    description = "Outbound internet access"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name = "${local.name_prefix}-sg"
  }
}

resource "aws_key_pair" "deploy" {
  key_name   = "${local.name_prefix}-deploy"
  public_key = local.public_key_material

  lifecycle {
    precondition {
      condition     = local.public_key_material != ""
      error_message = "Provide either public_key or public_key_path."
    }
  }

  tags = {
    Name = "${local.name_prefix}-deploy-key"
  }
}

resource "aws_iam_role" "compose_host" {
  name = "${local.name_prefix}-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect = "Allow"
        Principal = {
          Service = "ec2.amazonaws.com"
        }
        Action = "sts:AssumeRole"
      }
    ]
  })
}

resource "aws_iam_role_policy_attachment" "ssm" {
  role       = aws_iam_role.compose_host.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore"
}

resource "aws_iam_instance_profile" "compose_host" {
  name = "${local.name_prefix}-profile"
  role = aws_iam_role.compose_host.name
}

resource "aws_instance" "compose_host" {
  ami                         = data.aws_ami.ubuntu.id
  instance_type               = var.instance_type
  key_name                    = aws_key_pair.deploy.key_name
  subnet_id                   = local.default_subnet_id
  vpc_security_group_ids      = [aws_security_group.compose_host.id]
  associate_public_ip_address = true
  iam_instance_profile        = aws_iam_instance_profile.compose_host.name
  user_data                   = templatefile("${path.module}/user-data.sh", { deploy_path = var.deploy_path })

  root_block_device {
    volume_size           = var.root_volume_size
    volume_type           = "gp3"
    encrypted             = true
    delete_on_termination = true
  }

  metadata_options {
    http_endpoint               = "enabled"
    http_tokens                 = "required"
    http_put_response_hop_limit = 1
  }

  lifecycle {
    precondition {
      condition     = length(data.aws_subnets.default.ids) > 0
      error_message = "No default VPC subnet was found in the selected AWS region."
    }
  }

  tags = {
    Name = "${local.name_prefix}-host"
  }

  depends_on = [aws_iam_role_policy_attachment.ssm]
}

resource "aws_eip" "compose_host" {
  domain = "vpc"

  tags = {
    Name = "${local.name_prefix}-eip"
  }
}

resource "aws_eip_association" "compose_host" {
  allocation_id = aws_eip.compose_host.id
  instance_id   = aws_instance.compose_host.id
}
