locals {
  name = "${var.project}-${var.environment}"
  azs  = slice(data.aws_availability_zones.available.names, 0, 3)
  common_tags = merge(var.tags, { Project = var.project, Environment = var.environment, ManagedBy = "Terraform" })
  kafka_permissions = {
    "seat-inventory" = { topics = ["seat-inventory.events"], groups = [] }
    "booking" = { topics = ["booking.events", "payment.events"], groups = ["booking-payment-events"] }
    "payment" = { topics = ["payment.events"], groups = [] }
    "catalog" = { topics = ["catalog.events"], groups = ["catalog-projections"] }
  }
}
data "aws_availability_zones" "available" { state = "available" }

module "vpc" {
  source  = "terraform-aws-modules/vpc/aws"
  version = "5.21.0"
  name = local.name
  cidr = var.vpc_cidr
  azs = local.azs
  private_subnets = [for i, az in local.azs : cidrsubnet(var.vpc_cidr, 4, i)]
  public_subnets  = [for i, az in local.azs : cidrsubnet(var.vpc_cidr, 4, i + 8)]
  enable_nat_gateway = true
  single_nat_gateway = var.environment != "prod"
  one_nat_gateway_per_az = var.environment == "prod"
  enable_dns_hostnames = true
  enable_dns_support = true
  public_subnet_tags = { "kubernetes.io/role/elb" = "1" }
  private_subnet_tags = { "kubernetes.io/role/internal-elb" = "1", "karpenter.sh/discovery" = local.name }
  tags = local.common_tags
}

module "eks" {
  source  = "terraform-aws-modules/eks/aws"
  version = "20.36.0"
  cluster_name = local.name
  cluster_version = var.cluster_version
  cluster_enabled_log_types = ["api", "audit", "authenticator", "controllerManager", "scheduler"]
  cluster_endpoint_public_access = length(var.cluster_endpoint_public_access_cidrs) > 0
  cluster_endpoint_public_access_cidrs = var.cluster_endpoint_public_access_cidrs
  cluster_endpoint_private_access = true
  vpc_id = module.vpc.vpc_id
  subnet_ids = module.vpc.private_subnets
  enable_irsa = true
  cluster_addons = {
    coredns = { most_recent = true }
    kube-proxy = { most_recent = true }
    vpc-cni = {
      most_recent = true
      configuration_values = jsonencode({ enableNetworkPolicy = "true" })
    }
    eks-pod-identity-agent = { most_recent = true }
    aws-ebs-csi-driver = { most_recent = true }
  }
  eks_managed_node_groups = {
    applications = {
      name = "${local.name}-apps"
      instance_types = var.eks_node_instance_types
      min_size = var.eks_min_size
      desired_size = var.eks_desired_size
      max_size = var.eks_max_size
      capacity_type = "ON_DEMAND"
      labels = { workload = "applications" }
      update_config = { max_unavailable_percentage = 33 }
    }
  }
  tags = local.common_tags
}


data "aws_ec2_managed_prefix_list" "cloudfront_origin_facing" {
  name = "com.amazonaws.global.cloudfront.origin-facing"
}
resource "aws_security_group" "api_alb" {
  name_prefix = "${local.name}-api-alb-"
  description = "Only CloudFront origin-facing addresses may reach the API ALB"
  vpc_id = module.vpc.vpc_id
  ingress {
    description = "HTTPS from CloudFront origin-facing prefix list"
    from_port = 443
    to_port = 443
    protocol = "tcp"
    prefix_list_ids = [data.aws_ec2_managed_prefix_list.cloudfront_origin_facing.id]
  }
  egress {
    from_port = 0
    to_port = 0
    protocol = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
  tags = local.common_tags
}

resource "aws_security_group" "data" {
  name_prefix = "${local.name}-data-"
  description = "Private data services ingress from EKS worker nodes"
  vpc_id = module.vpc.vpc_id
  ingress {
    description = "PostgreSQL"
    from_port = 5432
    to_port = 5432
    protocol = "tcp"
    security_groups = [module.eks.node_security_group_id]
  }
  ingress {
    description = "Redis TLS"
    from_port = 6379
    to_port = 6379
    protocol = "tcp"
    security_groups = [module.eks.node_security_group_id]
  }
  ingress {
    description = "MSK IAM TLS"
    from_port = 9098
    to_port = 9098
    protocol = "tcp"
    security_groups = [module.eks.node_security_group_id]
  }
  egress { from_port = 0
to_port = 0
protocol = "-1"
cidr_blocks = ["0.0.0.0/0"] }
  tags = local.common_tags
}

resource "aws_db_subnet_group" "main" {
  name = "${local.name}-db"
  subnet_ids = module.vpc.private_subnets
  tags = local.common_tags
}
resource "aws_db_instance" "postgres" {
  identifier = "${local.name}-postgres"
  engine = "postgres"
  engine_version = "16.6"
  instance_class = var.db_instance_class
  allocated_storage = var.db_allocated_storage
  max_allocated_storage = var.db_max_allocated_storage
  storage_type = "gp3"
  storage_encrypted = true
  db_name = var.db_name
  username = var.db_username
  manage_master_user_password = true
  port = 5432
  db_subnet_group_name = aws_db_subnet_group.main.name
  vpc_security_group_ids = [aws_security_group.data.id]
  multi_az = var.environment == "prod"
  publicly_accessible = false
  backup_retention_period = var.environment == "prod" ? 14 : 7
  copy_tags_to_snapshot = true
  deletion_protection = var.environment == "prod"
  skip_final_snapshot = var.environment != "prod"
  final_snapshot_identifier = var.environment == "prod" ? "${local.name}-final" : null
  auto_minor_version_upgrade = true
  enabled_cloudwatch_logs_exports = ["postgresql", "upgrade"]
  performance_insights_enabled = true
  tags = local.common_tags
}

resource "aws_msk_cluster" "main" {
  cluster_name = "${local.name}-kafka"
  kafka_version = "3.7.x"
  number_of_broker_nodes = var.environment == "prod" ? 3 : 2
  broker_node_group_info {
    instance_type = var.msk_instance_type
    client_subnets = slice(module.vpc.private_subnets, 0, var.environment == "prod" ? 3 : 2)
    security_groups = [aws_security_group.data.id]
    storage_info { ebs_storage_info { volume_size = var.environment == "prod" ? 500 : 100 } }
  }
  encryption_info {
    encryption_in_transit { client_broker = "TLS"
in_cluster = true }
  }
  client_authentication {
    sasl { iam { enabled = true } }
  }
  enhanced_monitoring = "PER_TOPIC_PER_BROKER"
  logging_info {
    broker_logs { cloudwatch_logs { enabled = true
log_group = aws_cloudwatch_log_group.msk.name } }
  }
  tags = local.common_tags
}
resource "aws_cloudwatch_log_group" "msk" {
  name = "/aws/msk/${local.name}"
  retention_in_days = 30
  tags = local.common_tags
}

resource "aws_elasticache_subnet_group" "main" {
  name = "${local.name}-redis"
  subnet_ids = module.vpc.private_subnets
}
resource "aws_elasticache_replication_group" "redis" {
  replication_group_id = "${local.name}-redis"
  description = "BMS cache and ephemeral coordination"
  engine = "redis"
  engine_version = "7.1"
  node_type = var.redis_node_type
  num_cache_clusters = var.redis_num_cache_clusters
  port = 6379
  subnet_group_name = aws_elasticache_subnet_group.main.name
  security_group_ids = [aws_security_group.data.id]
  at_rest_encryption_enabled = true
  transit_encryption_enabled = true
  automatic_failover_enabled = var.redis_num_cache_clusters > 1
  multi_az_enabled = var.environment == "prod"
  snapshot_retention_limit = var.environment == "prod" ? 7 : 1
  apply_immediately = var.environment != "prod"
  tags = local.common_tags
}

resource "aws_s3_bucket" "frontend" {
  bucket_prefix = "${local.name}-frontend-"
  force_destroy = var.environment != "prod"
  tags = local.common_tags
}
resource "aws_s3_bucket_public_access_block" "frontend" {
  bucket = aws_s3_bucket.frontend.id
  block_public_acls = true
  block_public_policy = true
  ignore_public_acls = true
  restrict_public_buckets = true
}
resource "aws_s3_bucket_versioning" "frontend" {
  bucket = aws_s3_bucket.frontend.id
  versioning_configuration { status = "Enabled" }
}
resource "aws_s3_bucket_server_side_encryption_configuration" "frontend" {
  bucket = aws_s3_bucket.frontend.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}
resource "aws_s3_bucket_lifecycle_configuration" "frontend" {
  bucket = aws_s3_bucket.frontend.id
  rule {
    id = "expire-old-frontend-versions"
    status = "Enabled"
    noncurrent_version_expiration {
      noncurrent_days = 90
    }
  }
}
resource "aws_cloudfront_origin_access_control" "frontend" {
  name = "${local.name}-frontend-oac"
  description = "Private S3 origin access"
  origin_access_control_origin_type = "s3"
  signing_behavior = "always"
  signing_protocol = "sigv4"
}
resource "aws_cloudfront_distribution" "frontend" {
  enabled = true
  web_acl_id = aws_wafv2_web_acl.frontend.arn
  aliases = var.frontend_domain_aliases
  default_root_object = "index.html"
  origin {
    domain_name = aws_s3_bucket.frontend.bucket_regional_domain_name
    origin_id = "frontend-s3"
    origin_access_control_id = aws_cloudfront_origin_access_control.frontend.id
  }
  dynamic "origin" {
    for_each = var.api_origin_domain == null ? [] : [var.api_origin_domain]
    content {
      domain_name = origin.value
      origin_id = "api-alb"
      custom_origin_config {
        http_port = 80
        https_port = 443
        origin_protocol_policy = "https-only"
        origin_ssl_protocols = ["TLSv1.2"]
      }
    }
  }
  default_cache_behavior {
    allowed_methods = ["GET", "HEAD", "OPTIONS"]
    cached_methods = ["GET", "HEAD"]
    target_origin_id = "frontend-s3"
    viewer_protocol_policy = "redirect-to-https"
    compress = true
    forwarded_values { query_string = false
cookies { forward = "none" } }
  }
  dynamic "ordered_cache_behavior" {
    for_each = var.api_origin_domain == null ? [] : [var.api_origin_domain]
    content {
      path_pattern = "/api/*"
      target_origin_id = "api-alb"
      allowed_methods = ["DELETE", "GET", "HEAD", "OPTIONS", "PATCH", "POST", "PUT"]
      cached_methods = ["GET", "HEAD"]
      viewer_protocol_policy = "https-only"
      compress = true
      forwarded_values {
        query_string = true
        headers = ["*"]
        cookies { forward = "all" }
      }
      min_ttl = 0
      default_ttl = 0
      max_ttl = 0
    }
  }
  restrictions { geo_restriction { restriction_type = "none" } }
  viewer_certificate {
    cloudfront_default_certificate = var.acm_certificate_arn == null
    acm_certificate_arn = var.acm_certificate_arn
    ssl_support_method = var.acm_certificate_arn == null ? null : "sni-only"
    minimum_protocol_version = var.acm_certificate_arn == null ? "TLSv1.2_2021" : "TLSv1.2_2021"
  }
  tags = local.common_tags
}
data "aws_iam_policy_document" "frontend_bucket" {
  statement {
    actions = ["s3:GetObject"]
    resources = ["${aws_s3_bucket.frontend.arn}/*"]
    principals { type = "Service"
identifiers = ["cloudfront.amazonaws.com"] }
    condition { test = "StringEquals"
variable = "AWS:SourceArn"
values = [aws_cloudfront_distribution.frontend.arn] }
  }
}
resource "aws_s3_bucket_policy" "frontend" {
  bucket = aws_s3_bucket.frontend.id
  policy = data.aws_iam_policy_document.frontend_bucket.json
}

resource "aws_ecr_repository" "services" {
  for_each = toset(["seat-inventory", "booking", "payment", "catalog"])
  name = "${var.project}/${each.key}"
  image_tag_mutability = "IMMUTABLE"
  image_scanning_configuration { scan_on_push = true }
  encryption_configuration { encryption_type = "AES256" }
  tags = local.common_tags
}
resource "aws_ecr_lifecycle_policy" "services" {
  for_each = aws_ecr_repository.services
  repository = each.value.name
  policy = jsonencode({ rules = [{ rulePriority = 1, description = "Keep last 30 tagged images", selection = { tagStatus = "any", countType = "imageCountMoreThan", countNumber = 50 }, action = { type = "expire" } }] })
}

resource "aws_cloudwatch_metric_alarm" "rds_cpu" {
  alarm_name = "${local.name}-rds-high-cpu"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods = 3
  metric_name = "CPUUtilization"
  namespace = "AWS/RDS"
  period = 300
  statistic = "Average"
  threshold = 80
  dimensions = { DBInstanceIdentifier = aws_db_instance.postgres.id }
  alarm_description = "RDS CPU average >80% for 15 minutes"
  tags = local.common_tags
}

# GitHub Actions can assume this role using GitHub's OIDC provider
# Trust is restricted to one repository.
resource "aws_iam_openid_connect_provider" "github" {
  count = var.github_repository == null ? 0 : 1
  url = "https://token.actions.githubusercontent.com"
  client_id_list = ["sts.amazonaws.com"]
  thumbprint_list = ["6938fd4d98bab03faadb97b34396831e3780aea1"]
  tags = local.common_tags
}
data "aws_iam_policy_document" "github_trust" {
  count = var.github_repository == null ? 0 : 1
  statement {
    actions = ["sts:AssumeRoleWithWebIdentity"]
    principals { type = "Federated"
identifiers = [aws_iam_openid_connect_provider.github[0].arn] }
    condition { test = "StringEquals"
variable = "token.actions.githubusercontent.com:aud"
values = ["sts.amazonaws.com"] }
    condition { test = "StringLike"
variable = "token.actions.githubusercontent.com:sub"
values = ["repo:${var.github_repository}:*"] }
  }
}
resource "aws_iam_role" "github_deploy" {
  count = var.github_repository == null ? 0 : 1
  name = "${local.name}-github-deploy"
  assume_role_policy = data.aws_iam_policy_document.github_trust[0].json
  tags = local.common_tags
}
resource "aws_iam_role_policy" "github_deploy" {
  count = var.github_repository == null ? 0 : 1
  role = aws_iam_role.github_deploy[0].id
  policy = jsonencode({ Version = "2012-10-17", Statement = [
    { Effect = "Allow", Action = ["ecr:GetAuthorizationToken"], Resource = "*" },
    { Effect = "Allow", Action = ["ecr:BatchCheckLayerAvailability","ecr:CompleteLayerUpload","ecr:InitiateLayerUpload","ecr:PutImage","ecr:UploadLayerPart","ecr:BatchGetImage"], Resource = [for r in aws_ecr_repository.services : r.arn] },
    { Effect = "Allow", Action = ["eks:DescribeCluster"], Resource = [module.eks.cluster_arn] },
    { Effect = "Allow", Action = ["s3:PutObject","s3:DeleteObject","s3:ListBucket"], Resource = [aws_s3_bucket.frontend.arn, "${aws_s3_bucket.frontend.arn}/*"] },
    { Effect = "Allow", Action = ["cloudfront:CreateInvalidation"], Resource = [aws_cloudfront_distribution.frontend.arn] }
  ] })
}
resource "aws_eks_access_entry" "github" {
  count = var.github_repository == null ? 0 : 1
  cluster_name = module.eks.cluster_name
  principal_arn = aws_iam_role.github_deploy[0].arn
  type = "STANDARD"
}
resource "aws_eks_access_policy_association" "github" {
  count = var.github_repository == null ? 0 : 1
  cluster_name = module.eks.cluster_name
  principal_arn = aws_iam_role.github_deploy[0].arn
  policy_arn = "arn:aws:eks::aws:cluster-access-policy/AmazonEKSEditPolicy"
  access_scope {
    type = "namespace"
    namespaces = ["bms"]
  }
}

# External Secrets Operator reads only BMS-prefixed application secrets.
data "aws_iam_policy_document" "external_secrets_trust" {
  statement {
    actions = ["sts:AssumeRoleWithWebIdentity"]
    principals {
      type = "Federated"
      identifiers = [module.eks.oidc_provider_arn]
    }
    condition {
      test = "StringEquals"
      variable = "${replace(module.eks.cluster_oidc_issuer_url, "https://", "")}:aud"
      values = ["sts.amazonaws.com"]
    }
    condition {
      test = "StringEquals"
      variable = "${replace(module.eks.cluster_oidc_issuer_url, "https://", "")}:sub"
      values = ["system:serviceaccount:external-secrets:external-secrets"]
    }
  }
}
resource "aws_iam_role" "external_secrets" {
  name = "${local.name}-external-secrets"
  assume_role_policy = data.aws_iam_policy_document.external_secrets_trust.json
  tags = local.common_tags
}
resource "aws_iam_role_policy" "external_secrets" {
  role = aws_iam_role.external_secrets.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = ["secretsmanager:GetSecretValue", "secretsmanager:DescribeSecret"]
      Resource = "arn:aws:secretsmanager:${var.aws_region}:*:secret:bms/${var.environment}/*"
    }]
  })
}

data "aws_caller_identity" "current" {}
data "aws_iam_policy_document" "pod_identity_trust" {
  statement {
    actions = ["sts:AssumeRole", "sts:TagSession"]
    principals {
      type = "Service"
      identifiers = ["pods.eks.amazonaws.com"]
    }
  }
}
resource "aws_iam_role" "service_kafka" {
  for_each = toset(["seat-inventory", "booking", "payment", "catalog"])
  name = "${local.name}-${each.key}-kafka"
  assume_role_policy = data.aws_iam_policy_document.pod_identity_trust.json
  tags = local.common_tags
}
resource "aws_iam_role_policy" "service_kafka" {
  for_each = aws_iam_role.service_kafka
  role = each.value.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = concat(
      [
        { Effect = "Allow", Action = ["kafka-cluster:Connect", "kafka-cluster:DescribeCluster"], Resource = [aws_msk_cluster.main.arn] },
        {
          Effect = "Allow"
          Action = ["kafka-cluster:DescribeTopic", "kafka-cluster:ReadData", "kafka-cluster:WriteData"]
          Resource = [for topic in local.kafka_permissions[each.key].topics : format("%s/%s", replace(aws_msk_cluster.main.arn, ":cluster/", ":topic/"), topic)]
        }
      ],
      length(local.kafka_permissions[each.key].groups) > 0 ? [
        {
          Effect = "Allow"
          Action = ["kafka-cluster:DescribeGroup", "kafka-cluster:AlterGroup"]
          Resource = [for group in local.kafka_permissions[each.key].groups : format("%s/%s", replace(aws_msk_cluster.main.arn, ":cluster/", ":group/"), group)]
        }
      ] : []
    )
  })
}
resource "aws_eks_pod_identity_association" "service_kafka" {
  for_each = aws_iam_role.service_kafka
  cluster_name = module.eks.cluster_name
  namespace = "bms"
  service_account = each.key
  role_arn = each.value.arn
}

data "aws_iam_policy_document" "otel_pod_identity_trust" {
  statement {
    actions = ["sts:AssumeRole", "sts:TagSession"]
    principals {
      type = "Service"
      identifiers = ["pods.eks.amazonaws.com"]
    }
  }
}
resource "aws_iam_role" "otel_collector" {
  name = "${local.name}-otel-xray"
  assume_role_policy = data.aws_iam_policy_document.otel_pod_identity_trust.json
  tags = local.common_tags
}
resource "aws_iam_role_policy" "otel_collector" {
  role = aws_iam_role.otel_collector.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = ["xray:PutTraceSegments", "xray:PutTelemetryRecords"]
      Resource = "*"
    }]
  })
}
resource "aws_eks_pod_identity_association" "otel_collector" {
  cluster_name = module.eks.cluster_name
  namespace = "observability"
  service_account = "otel-collector"
  role_arn = aws_iam_role.otel_collector.arn
}

resource "aws_wafv2_web_acl" "frontend" {
  provider = aws.use1
  name = "${local.name}-edge"
  description = "Managed protections and basic rate limiting for BookMyShow edge traffic"
  scope = "CLOUDFRONT"
  default_action { allow {} }
  rule {
    name = "AWSManagedCommonRules"
    priority = 10
    override_action { none {} }
    statement {
      managed_rule_group_statement {
        name = "AWSManagedRulesCommonRuleSet"
        vendor_name = "AWS"
      }
    }
    visibility_config {
      cloudwatch_metrics_enabled = true
      metric_name = "${local.name}-common"
      sampled_requests_enabled = true
    }
  }
  rule {
    name = "AWSManagedKnownBadInputs"
    priority = 20
    override_action { none {} }
    statement {
      managed_rule_group_statement {
        name = "AWSManagedRulesKnownBadInputsRuleSet"
        vendor_name = "AWS"
      }
    }
    visibility_config {
      cloudwatch_metrics_enabled = true
      metric_name = "${local.name}-bad-inputs"
      sampled_requests_enabled = true
    }
  }
  rule {
    name = "PerIpRateLimit"
    priority = 30
    action { block {} }
    statement {
      rate_based_statement {
        limit = 2000
        aggregate_key_type = "IP"
      }
    }
    visibility_config {
      cloudwatch_metrics_enabled = true
      metric_name = "${local.name}-rate-limit"
      sampled_requests_enabled = true
    }
  }
  visibility_config {
    cloudwatch_metrics_enabled = true
    metric_name = "${local.name}-waf"
    sampled_requests_enabled = true
  }
  tags = local.common_tags
}
resource "aws_cloudwatch_log_group" "waf" {
  provider = aws.use1
  name = "aws-waf-logs-${local.name}"
  retention_in_days = 30
  tags = local.common_tags
}
resource "aws_wafv2_web_acl_logging_configuration" "frontend" {
  provider = aws.use1
  resource_arn = aws_wafv2_web_acl.frontend.arn
  log_destination_configs = [aws_cloudwatch_log_group.waf.arn]
  depends_on = [aws_cloudwatch_log_resource_policy.waf]
  redacted_fields {
    single_header { name = "authorization" }
  }
  redacted_fields {
    single_header { name = "cookie" }
  }
}

resource "aws_cloudwatch_log_resource_policy" "waf" {
  provider = aws.use1
  policy_name = "${local.name}-waf-logs"
  policy_document = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Principal = { Service = "delivery.logs.amazonaws.com" }
      Action = ["logs:CreateLogStream", "logs:PutLogEvents"]
      Resource = "${aws_cloudwatch_log_group.waf.arn}:*"
      Condition = {
        StringEquals = { "aws:SourceAccount" = data.aws_caller_identity.current.account_id }
      }
    }]
  })
}

resource "aws_cloudwatch_metric_alarm" "rds_connections" {
  alarm_name = "${local.name}-rds-high-connections"
  comparison_operator = "GreaterThanThreshold"
  evaluation_periods = 3
  metric_name = "DatabaseConnections"
  namespace = "AWS/RDS"
  period = 300
  statistic = "Average"
  threshold = 150
  dimensions = { DBInstanceIdentifier = aws_db_instance.postgres.id }
  alarm_description = "RDS connection count remains above 150"
  tags = local.common_tags
}
resource "aws_cloudwatch_metric_alarm" "rds_free_storage" {
  alarm_name = "${local.name}-rds-low-free-storage"
  comparison_operator = "LessThanThreshold"
  evaluation_periods = 2
  metric_name = "FreeStorageSpace"
  namespace = "AWS/RDS"
  period = 300
  statistic = "Average"
  threshold = 10737418240
  dimensions = { DBInstanceIdentifier = aws_db_instance.postgres.id }
  alarm_description = "RDS free storage is below 10 GiB"
  tags = local.common_tags
}

resource "aws_cloudfront_function" "spa" {
  name = "${local.name}-spa-routing"
  runtime = "cloudfront-js-2.0"
  comment = "Rewrite Angular client-side routes to index.html; leave /api paths untouched"
  publish = true
  code = <<-JS
    function handler(event) {
      var request = event.request;
      var uri = request.uri;
      if (uri.indexOf('/api/') !== 0 && uri.indexOf('.') === -1) {
        request.uri = '/index.html';
      }
      return request;
    }
  JS
}

resource "aws_cloudwatch_log_group" "application" {
  name = "/aws/eks/${local.name}/application"
  retention_in_days = var.environment == "prod" ? 90 : 30
  tags = local.common_tags
}
data "aws_iam_policy_document" "fluent_bit_pod_identity_trust" {
  statement {
    actions = ["sts:AssumeRole", "sts:TagSession"]
    principals {
      type = "Service"
      identifiers = ["pods.eks.amazonaws.com"]
    }
  }
}
resource "aws_iam_role" "fluent_bit" {
  name = "${local.name}-fluent-bit-logs"
  assume_role_policy = data.aws_iam_policy_document.fluent_bit_pod_identity_trust.json
  tags = local.common_tags
}
resource "aws_iam_role_policy" "fluent_bit" {
  role = aws_iam_role.fluent_bit.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      { Effect = "Allow", Action = ["logs:CreateLogStream", "logs:PutLogEvents"], Resource = ["${aws_cloudwatch_log_group.application.arn}:*"] },
      { Effect = "Allow", Action = ["logs:DescribeLogStreams"], Resource = ["*"] }
    ]
  })
}
resource "aws_eks_pod_identity_association" "fluent_bit" {
  cluster_name = module.eks.cluster_name
  namespace = "amazon-cloudwatch"
  service_account = "aws-for-fluent-bit"
  role_arn = aws_iam_role.fluent_bit.arn
}

data "aws_iam_policy_document" "ebs_csi_pod_identity_trust" {
  statement {
    actions = ["sts:AssumeRole", "sts:TagSession"]
    principals {
      type = "Service"
      identifiers = ["pods.eks.amazonaws.com"]
    }
  }
}
resource "aws_iam_role" "ebs_csi" {
  name = "${local.name}-ebs-csi"
  assume_role_policy = data.aws_iam_policy_document.ebs_csi_pod_identity_trust.json
  tags = local.common_tags
}
resource "aws_iam_role_policy_attachment" "ebs_csi" {
  role = aws_iam_role.ebs_csi.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonEBSCSIDriverPolicy"
}
resource "aws_eks_pod_identity_association" "ebs_csi" {
  cluster_name = module.eks.cluster_name
  namespace = "kube-system"
  service_account = "ebs-csi-controller-sa"
  role_arn = aws_iam_role.ebs_csi.arn
}
