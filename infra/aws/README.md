# AWS deployment

The Terraform implementation is in `infra/terraform/`. See its README and `docs/phase-6-production-operations.md` for prerequisites, plan/apply, secrets bootstrap, cluster add-ons, deploy, and rollback.

## Main resources

- VPC with public/private subnets across three Availability Zones
- Private EKS cluster and managed node group
- Encrypted RDS PostgreSQL with RDS-managed master credentials
- MSK Kafka with TLS and SASL/IAM
- TLS-enabled ElastiCache Redis
- S3 + CloudFront OAC for Angular, optional API ALB origin, and AWS WAF
- ECR repositories and GitHub Actions OIDC role
- EKS Pod Identity roles for service Kafka access, External Secrets and OpenTelemetry

## Operational scripts

- `bootstrap-databases.sh`: creates per-service PostgreSQL roles/databases and Secrets Manager payloads.
- `create-aws-lb-controller-iam.sh`: creates a repository/cluster-scoped OIDC role using the pinned AWS Load Balancer Controller IAM policy.
- `install-cluster-addons.sh`: installs External Secrets, AWS Load Balancer Controller, metrics-server, kube-prometheus-stack and ADOT.
- `create-msk-topics.sh`: creates domain topics using MSK IAM authentication.

Do not run scripts against production without an approved change. Never commit Terraform state, tfvars containing secrets, kubeconfigs or secret values.
