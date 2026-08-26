locals {
  name_prefix = "${var.project_name}-${var.environment}"

  common_tags = {
    Project     = var.project_name
    Environment = var.environment
    ManagedBy   = "terraform"
  }

  public_subnets = {
    for index, cidr in var.public_subnet_cidrs : index => {
      availability_zone = var.availability_zones[index]
      cidr_block        = cidr
    }
  }

  private_subnets = {
    for index, cidr in var.private_subnet_cidrs : index => {
      availability_zone = var.availability_zones[index]
      cidr_block        = cidr
    }
  }
}

resource "aws_vpc" "main" {
  cidr_block           = var.vpc_cidr
  enable_dns_hostnames = true
  enable_dns_support   = true

  tags = {
    Name = "${local.name_prefix}-vpc"
  }
}

resource "aws_subnet" "public" {
  for_each = local.public_subnets

  vpc_id                  = aws_vpc.main.id
  cidr_block              = each.value.cidr_block
  availability_zone       = each.value.availability_zone
  map_public_ip_on_launch = true

  tags = {
    Name                                             = "${local.name_prefix}-public-${each.value.availability_zone}"
    Tier                                             = "public"
    "kubernetes.io/cluster/${local.name_prefix}-eks" = "shared"
    "kubernetes.io/role/elb"                         = "1"
  }
}

resource "aws_subnet" "private" {
  for_each = local.private_subnets

  vpc_id            = aws_vpc.main.id
  cidr_block        = each.value.cidr_block
  availability_zone = each.value.availability_zone

  tags = {
    Name                                             = "${local.name_prefix}-private-${each.value.availability_zone}"
    Tier                                             = "private"
    "kubernetes.io/cluster/${local.name_prefix}-eks" = "shared"
    "kubernetes.io/role/internal-elb"                = "1"
  }
}

resource "aws_internet_gateway" "main" {
  vpc_id = aws_vpc.main.id

  tags = {
    Name = "${local.name_prefix}-igw"
  }
}

resource "aws_route_table" "public" {
  vpc_id = aws_vpc.main.id

  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.main.id
  }

  tags = {
    Name = "${local.name_prefix}-public-rt"
    Tier = "public"
  }
}

resource "aws_route_table_association" "public" {
  for_each = aws_subnet.public

  subnet_id      = each.value.id
  route_table_id = aws_route_table.public.id
}

resource "aws_eip" "nat" {
  count = var.enable_nat_gateway ? 1 : 0

  domain = "vpc"

  tags = {
    Name = "${local.name_prefix}-nat-eip"
  }
}

resource "aws_nat_gateway" "main" {
  count = var.enable_nat_gateway ? 1 : 0

  allocation_id = aws_eip.nat[0].id
  subnet_id     = aws_subnet.public["0"].id

  tags = {
    Name = "${local.name_prefix}-nat"
  }

  depends_on = [aws_internet_gateway.main]
}

resource "aws_route_table" "private" {
  vpc_id = aws_vpc.main.id

  dynamic "route" {
    for_each = var.enable_nat_gateway ? [aws_nat_gateway.main[0].id] : []

    content {
      cidr_block     = "0.0.0.0/0"
      nat_gateway_id = route.value
    }
  }

  tags = {
    Name = "${local.name_prefix}-private-rt"
    Tier = "private"
  }
}

resource "aws_route_table_association" "private" {
  for_each = aws_subnet.private

  subnet_id      = each.value.id
  route_table_id = aws_route_table.private.id
}

resource "aws_security_group" "eks" {
  name        = "${local.name_prefix}-eks-sg"
  description = "EKS workload security group for the learning environment."
  vpc_id      = aws_vpc.main.id

  egress {
    description = "Allow workloads to reach AWS APIs and downstream services."
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = {
    Name = "${local.name_prefix}-eks-sg"
  }
}

resource "aws_security_group" "rds" {
  name        = "${local.name_prefix}-rds-sg"
  description = "RDS security group accepting PostgreSQL traffic from EKS workloads."
  vpc_id      = aws_vpc.main.id

  ingress {
    description     = "PostgreSQL from EKS workloads."
    from_port       = 5432
    to_port         = 5432
    protocol        = "tcp"
    security_groups = [
      aws_security_group.eks.id,
      aws_eks_cluster.main.vpc_config[0].cluster_security_group_id
    ]
  }

  tags = {
    Name = "${local.name_prefix}-rds-sg"
  }
}

resource "aws_security_group" "msk" {
  name        = "${local.name_prefix}-msk-sg"
  description = "MSK security group accepting Kafka broker traffic from EKS workloads."
  vpc_id      = aws_vpc.main.id

  ingress {
    description     = "Kafka plaintext broker traffic from EKS workloads."
    from_port       = 9092
    to_port         = 9092
    protocol        = "tcp"
    security_groups = [
      aws_security_group.eks.id,
      aws_eks_cluster.main.vpc_config[0].cluster_security_group_id
    ]
  }

  tags = {
    Name = "${local.name_prefix}-msk-sg"
  }
}

resource "aws_security_group" "elasticache" {
  name        = "${local.name_prefix}-elasticache-sg"
  description = "ElastiCache security group accepting Redis traffic from EKS workloads."
  vpc_id      = aws_vpc.main.id

  ingress {
    description     = "Redis from EKS workloads."
    from_port       = 6379
    to_port         = 6379
    protocol        = "tcp"
    security_groups = [
      aws_security_group.eks.id,
      aws_eks_cluster.main.vpc_config[0].cluster_security_group_id
    ]
  }

  tags = {
    Name = "${local.name_prefix}-elasticache-sg"
  }
}
