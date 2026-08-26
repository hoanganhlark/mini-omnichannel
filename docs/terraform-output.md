
Outputs:

aws_region = "ap-southeast-1"                                                                                                                                                                                                       
cloudwatch_application_log_group_name = "/aws/containerinsights/mini-omnichannel-dev-eks/application"
common_tags = {
"Environment" = "dev"
"ManagedBy" = "terraform"
"Project" = "mini-omnichannel"
}
ecr_repository_urls = {
"notification" = "243772032668.dkr.ecr.ap-southeast-1.amazonaws.com/mini-omnichannel-notification"
"order" = "243772032668.dkr.ecr.ap-southeast-1.amazonaws.com/mini-omnichannel-order"
"stock" = "243772032668.dkr.ecr.ap-southeast-1.amazonaws.com/mini-omnichannel-stock"
}
eks_cluster_endpoint = "https://B74F7288887DD6D7A63ED1AEC8BED599.gr7.ap-southeast-1.eks.amazonaws.com"
eks_cluster_name = "mini-omnichannel-dev-eks"
eks_node_group_name = "mini-omnichannel-dev-default-ng"
msk_bootstrap_brokers = "b-1.miniomnichannelde.yfnbxg.c5.kafka.ap-southeast-1.amazonaws.com:9092,b-2.miniomnichannelde.yfnbxg.c5.kafka.ap-southeast-1.amazonaws.com:9092"
name_prefix = "mini-omnichannel-dev"
private_subnet_ids = [
"subnet-09955a64a6372982c",
"subnet-03da1721f19b577b1",
]
public_subnet_ids = [
"subnet-0367dd553ec766771",
"subnet-005babca079571743",
]
rds_database_name = "miniomnichannel"
rds_endpoint = "mini-omnichannel-dev-postgres.c3aggsa4ucun.ap-southeast-1.rds.amazonaws.com"
rds_port = 5432
redis_port = 6379
redis_primary_endpoint = "mini-omnichannel-dev-redis.mu4jn2.ng.0001.apse1.cache.amazonaws.com"
security_group_ids = {
"eks" = "sg-07fcf0f2d59352d22"
"elasticache" = "sg-0cb691f2d34e6e454"
"msk" = "sg-092ec95e95aef3190"
"rds" = "sg-0c95d4f795993224c"
}
vpc_id = "vpc-010546077d85934d1"
