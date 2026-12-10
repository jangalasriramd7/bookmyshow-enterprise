output "cluster_name" {
  value = module.eks.cluster_name
}
output "cluster_endpoint" {
  value = module.eks.cluster_endpoint
}
output "ecr_repository_urls" {
  value = { for k, v in aws_ecr_repository.services : k => v.repository_url }
}
output "postgres_endpoint" {
  value = aws_db_instance.postgres.address
}
output "postgres_master_secret_arn" {
  value = aws_db_instance.postgres.master_user_secret[0].secret_arn
}
output "msk_bootstrap_brokers_sasl_iam" {
  value = aws_msk_cluster.main.bootstrap_brokers_sasl_iam
}
output "redis_primary_endpoint" {
  value = aws_elasticache_replication_group.redis.primary_endpoint_address
}
output "frontend_bucket" {
  value = aws_s3_bucket.frontend.bucket
}
output "cloudfront_domain" {
  value = aws_cloudfront_distribution.frontend.domain_name
}
output "github_deploy_role_arn" {
  value = try(aws_iam_role.github_deploy[0].arn, null)
}
output "external_secrets_role_arn" {
  value = aws_iam_role.external_secrets.arn
}
output "eks_oidc_provider_arn" {
  value = module.eks.oidc_provider_arn
}
output "eks_oidc_issuer_url" {
  value = module.eks.cluster_oidc_issuer_url
}
output "otel_collector_role_arn" {
  value = aws_iam_role.otel_collector.arn
}

output "application_log_group_name" {
  value = aws_cloudwatch_log_group.application.name
}
output "fluent_bit_role_arn" {
  value = aws_iam_role.fluent_bit.arn
}

output "api_alb_security_group_id" {
  value = aws_security_group.api_alb.id
}

output "vpc_id" {
  value = module.vpc.vpc_id
}
output "cloudfront_distribution_id" {
  value = aws_cloudfront_distribution.frontend.id
}

output "ebs_csi_role_arn" {
  value = aws_iam_role.ebs_csi.arn
}
