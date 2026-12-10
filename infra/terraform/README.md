# AWS infrastructure (Terraform)

## What it provisions

- Three-AZ VPC with public/private subnets and NAT (one NAT in non-prod, one per AZ in prod).
- Private EKS cluster, managed node group, EKS Pod Identity agent, EBS CSI storage driver, control-plane audit/API logs.
- Encrypted Multi-AZ-capable RDS PostgreSQL with RDS-managed master password in Secrets Manager.
- Amazon MSK with TLS in transit and SASL/IAM authentication, CloudWatch broker logs.
- Encrypted, TLS-enabled ElastiCache Redis replication group.
- Private versioned S3 bucket + CloudFront OAC for Angular assets, SPA routing function, optional `/api/*` ALB origin and CloudFront-scope AWS WAF.
- API ALB security group restricted to the AWS-managed CloudFront origin-facing prefix list, preventing direct ALB bypass of the CloudFront/WAF edge.
- Immutable, scan-on-push ECR repositories for all four services.
- Pod Identity roles for topic-scoped Kafka access, Fluent Bit CloudWatch log shipping, EBS CSI storage and ADOT/X-Ray; an External Secrets Operator role restricted to `bms/<environment>/*`.
- Optional GitHub Actions OIDC deployment role, scoped to the configured repository and `bms` namespace.
- Basic RDS CPU alarm.

## Prerequisites

Terraform 1.8+, AWS CLI v2, an AWS account, and credentials with permissions to create the listed infrastructure. Configure remote state with an encrypted S3 bucket and DynamoDB lock table before team use. Do not commit state files.

The GitHub OIDC provider is created only when `github_repository` is set. If your account already has the GitHub Actions OIDC provider, import it into state rather than creating a duplicate.

## Plan and apply

```bash
cd infra/terraform
cp dev.tfvars.example dev.tfvars
# Edit account-specific values and repository name.
terraform init
terraform fmt -recursive
terraform validate
terraform plan -var-file=dev.tfvars -out=dev.plan
terraform apply dev.plan
```

For production use `prod.tfvars.example`, peer-review the plan and apply only through an approved change. Destroying production is protected by RDS deletion protection, but VPC/EKS/other resources still require strict change control.

The EKS API is private by default. Use a self-hosted GitHub Actions runner in the VPC or a controlled VPN/bastion to run `kubectl`. If public API access is unavoidable, set `cluster_endpoint_public_access_cidrs` to a narrow, static CIDR list. Never use `0.0.0.0/0`.

## Database bootstrap

Terraform creates an encrypted RDS instance and stores its master credentials in RDS-managed Secrets Manager. After apply:

1. Read `postgres_endpoint` and `postgres_master_secret_arn` from Terraform outputs.
2. Ensure the private runner can reach RDS on 5432.
3. Run `infra/aws/bootstrap-databases.sh` with `AWS_REGION`, `ENVIRONMENT`, `DB_HOST`, `DB_MASTER_SECRET_ARN` and `MONGODB_URI` set.
4. The script creates four isolated PostgreSQL roles/databases and publishes the JSON secrets expected by the External Secrets manifests. It also creates payment webhook and internal Saga secrets.
5. Configure the `MONGODB_URI` for a TLS-enabled, supported MongoDB deployment (MongoDB Atlas or DocumentDB after compatibility testing).

The script can be rerun to rotate the app DB passwords and refresh the corresponding Secrets Manager values. Coordinate rotation with pod restarts.

## Managed service notes

- RDS `db_name` is the initial `bms_booking` database; the bootstrap script creates the other service databases and separate app users.
- DocumentDB is not provisioned by this stack. MongoDB Atlas is the preferred managed option until DocumentDB feature compatibility and query behavior have been validated.
- MSK uses SASL/IAM on port 9098. Spring services include `aws-msk-iam-auth` 2.3.9 with Kafka clients 3.9.2 and the AWS-documented `IAMLoginModule`/`IAMClientCallbackHandler` configuration; each service account receives a topic/group-scoped Pod Identity role. The EKS VPC CNI add-on enables NetworkPolicy enforcement.
- Redis TLS is enabled. Catalog pods set `spring.data.redis.ssl.enabled=true`.
- The OIDC issuer is external to this stack. Configure a managed identity provider (or production Keycloak) and update the environment overlay and Angular runtime config. The local Keycloak realm is for development only.
- For CloudFront `/api/*` routing, create the ALB ingress first, configure a DNS name such as `api.example.com` with a certificate matching that name, then set `api_origin_domain`. The CloudFront viewer certificate must be in `us-east-1`.
- RDS, MSK, EKS, NAT gateways, Redis and CloudFront incur ongoing charges. Review AWS Pricing Calculator for the target region and expected traffic before applying. Non-prod still incurs a meaningful baseline cost.

## Secrets and least privilege

External Secrets Operator is installed with the IAM role output `external_secrets_role_arn`. Store application secrets under `bms/<environment>/...`; do not use Kubernetes literals for credentials. GitHub Actions assumes its role with OIDC, not long-lived AWS keys. The deployment role is scoped to ECR push, CloudFront invalidation, and EKS edit in namespace `bms`.

## State backend

The root deliberately does not create its own state backend, to avoid a bootstrap cycle. Before production, configure an S3 backend with versioning, SSE-KMS, bucket public access block, access logging, and a DynamoDB lock table. The example state backend is documented in `backend.hcl.example`.
