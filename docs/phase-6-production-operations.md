# Phase 6: production operations and AWS deployment

Phase 6 adds infrastructure-as-code and deployment/operations scaffolding. It does not provision AWS resources automatically; run Terraform only in an AWS account after reviewing the plan and expected costs.

## AWS architecture

```text
Browser
  |
CloudFront + AWS WAF
  |-- private S3 origin (Angular SPA, OAC)
  `-- optional HTTPS API origin (api.example.com)
        |
      ALB / AWS Load Balancer Controller
        |
      EKS private worker nodes with EBS CSI gp3 persistent volumes
        |-- seat-inventory-service
        |-- booking-service
        |-- payment-service
        `-- catalog-service
             |-- RDS PostgreSQL (database per service)
             |-- MSK Kafka (SASL/IAM)
             |-- ElastiCache Redis (TLS)
             `-- MongoDB Atlas / DocumentDB (not created by Terraform)

Cross-cutting:
- External Secrets Operator + Secrets Manager
- EKS Pod Identity for MSK, External Secrets and ADOT
- Prometheus + Grafana + Alertmanager
- OpenTelemetry Collector -> AWS X-Ray
- Structured Spring Boot JSON logs -> Fluent Bit -> CloudWatch Logs
- CloudWatch EKS control-plane, MSK, RDS and WAF logs
```

## 1. Terraform

See `infra/terraform/README.md`.

- Copy `backend.tf.example` to `backend.tf` and configure a pre-created encrypted/versioned S3 state bucket and DynamoDB lock table for team/production use.
- Copy the environment tfvars example, edit region, VPC CIDR, node/database sizes and GitHub repository.
- Run `terraform init`, `terraform fmt -check`, `terraform validate`, inspect `terraform plan`, then apply through an approved change.
- EKS API access is private by default. Use a runner inside the VPC or controlled VPN. Do not open the API to `0.0.0.0/0`.
- RDS master credentials are managed by RDS in Secrets Manager. App users are separate per service.
- Terraform creates CloudFront + WAF, S3, ECR, VPC, EKS, RDS, MSK, Redis, EBS CSI and Pod Identity roles.

## 2. Bootstrap databases and secrets

Run `infra/aws/bootstrap-databases.sh` from a private admin host with AWS CLI, `jq`, `psql` and `openssl`. Required environment variables:

- `AWS_REGION`
- `ENVIRONMENT` (`dev`, `qa`, `staging`, `prod`)
- `DB_HOST` (private RDS endpoint)
- `DB_MASTER_SECRET_ARN` (RDS-managed master secret ARN)
- `MONGODB_URI` (TLS-enabled MongoDB Atlas/DocumentDB URI)

The script creates `bms_inventory`, `bms_booking`, `bms_payment`, `bms_catalog` and individual app roles. It writes DB connection JSON, Mongo URI, payment webhook secret, internal Saga key and Grafana credentials to Secrets Manager under `bms/<environment>/...`. It does not print secret values.

Configure MongoDB backup, encryption, private connectivity and compatibility before production. DocumentDB is intentionally not provisioned by this Terraform stack.


## 3. Bootstrap platform add-ons

1. Create the AWS Load Balancer Controller IAM role using `infra/aws/create-aws-lb-controller-iam.sh` and the pinned controller release policy. Supply `AWS_REGION`, `AWS_ACCOUNT_ID`, `EKS_CLUSTER_NAME`, `EKS_OIDC_PROVIDER_ARN`, `EKS_OIDC_ISSUER_URL` and `AWS_LB_CONTROLLER_VERSION`.
2. Set `EXTERNAL_SECRETS_ROLE_ARN` from Terraform output and `AWS_LB_CONTROLLER_ROLE_ARN` from the IAM role script output.
3. Choose explicit chart versions and set all required variables in `infra/aws/install-cluster-addons.sh`: `AWS_REGION`, `EKS_CLUSTER_NAME`, `VPC_ID`, `ENVIRONMENT`, both IAM role ARNs, `EXTERNAL_SECRETS_CHART_VERSION`, `AWS_LB_CONTROLLER_CHART_VERSION`, `PROMETHEUS_STACK_CHART_VERSION`, `OTEL_CHART_VERSION` and `METRICS_SERVER_CHART_VERSION`.
4. First run the database/secret bootstrap in section 2. Then run the add-on installer from an administrator context with access to the private cluster. It installs External Secrets Operator, AWS Load Balancer Controller, metrics-server, kube-prometheus-stack, Fluent Bit and the ADOT collector.
5. The installer creates namespaces, ClusterSecretStore, Grafana admin ExternalSecret, ServiceMonitor, PrometheusRule and CloudWatch log shipping resources.

The ADOT collector receives OTLP traces and exports to AWS X-Ray. Its IAM permissions are restricted to trace ingestion. Fluent Bit ships structured JSON container logs to the Terraform-managed CloudWatch log group; pin its image to a tested immutable version before production. The collector image is pinned in `infra/observability/otel-collector-values.yaml`; chart versions are passed explicitly to the installer.

## 4. Kafka

MSK uses TLS plus SASL/IAM on port 9098. Each Spring service has a distinct topic/group-scoped EKS Pod Identity role and uses `aws-msk-iam-auth` 2.3.9 with the documented `IAMLoginModule` and `IAMClientCallbackHandler` configuration.

Run `infra/aws/create-msk-topics.sh` from a host with network access to MSK, AWS credentials, Kafka CLI and the AWS MSK IAM auth JAR. Set `MSK_BOOTSTRAP_SERVERS`, `KAFKA_HOME`, `KAFKA_IAM_AUTH_JAR` (the `aws-msk-iam-auth-2.3.9-all.jar` file), `ENVIRONMENT` and `AWS_REGION`. It creates the four domain topics with replication factor 2 in non-prod and 3 in prod.

## 5. Deploy services

Before applying an environment overlay:
- Replace `REPLACE_*` values with Terraform outputs.
- Set the real OIDC issuer and CORS origin.
- Set the ingress ACM certificate ARN.
- Confirm ExternalSecrets are Ready and the `bms` namespace exists.

Kustomize:

```bash
kubectl apply -k infra/k8s/overlays/dev
```

Alternative Helm deployment:

```bash
helm lint infra/helm/bms-services
helm upgrade --install bms infra/helm/bms-services -n bms   -f infra/helm/bms-services/values-dev.yaml
```

Use one deployment method per environment. The ExternalSecret manifests are shared with both deployment approaches and must be installed before pods start.

## 6. CloudFront, DNS and frontend

- Request/validate the CloudFront viewer certificate in `us-east-1`.
- Request/validate the ALB API certificate in the ALB region.
- Configure `api_origin_domain` (for example `api.example.com`) and set a matching DNS record to the ALB once its ingress is provisioned.
- Configure `frontend_domain_aliases` and `acm_certificate_arn` for the CloudFront distribution.
- Update the frontend OIDC client redirect URI and web origin to the CloudFront hostname.
- Set GitHub environment variables used by `.github/workflows/production-deploy.yml`: `AWS_ROLE_ARN`, `AWS_REGION`, `EKS_CLUSTER_NAME`, `DEPLOY_ENVIRONMENT`, `FRONTEND_BUCKET`, `CLOUDFRONT_DISTRIBUTION_ID`, `KEYCLOAK_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID` and `SMOKE_TEST_URL` (the public catalog API URL).
- Use a self-hosted runner labelled `bms-eks-deploy` inside the VPC. It needs Docker, AWS CLI, kubectl, kustomize, Node 22 and network access to ECR, S3, CloudFront and the private EKS API.

The workflow builds immutable SHA-tagged images, pushes ECR, updates the selected overlay, waits for rollouts, builds Angular with runtime OIDC config, syncs S3 and invalidates CloudFront.

## 7. Observability and testing

- `infra/observability/kube-prometheus-stack-values.yaml`: Prometheus retention, Grafana persistence and dashboard sidecar.
- `grafana-dashboard-configmap.yaml`: service health dashboard.
- `bms-service-monitors.yaml`: scrape Spring Actuator Prometheus endpoints.
- `bms-alert-rules.yaml`: availability, 5xx, p95, Hikari and JVM alerts.
- `otel-collector-config.yaml`: OTLP receiver and AWS X-Ray exporter.
- `tests/performance`: k6 discovery/inventory and seat hold/release load tests.
- `tests/chaos/kill-one-pod.sh`: controlled single-pod disruption test.
- `docs/runbooks`: incident response, deployment rollback, capacity and DR.

Run load/chaos/restore exercises only in a dedicated non-production environment and record actual results. Do not claim the RPO/RTO targets in the DR runbook until restore exercises have passed.

## Production readiness gaps

This is a production deployment foundation, not a certified production release:
- The Terraform topology is single-region. Cross-region RDS, S3, MongoDB and Kafka recovery is not provisioned.
- Replace the Fluent Bit `stable` tag with a tested immutable image tag/digest and set CloudWatch log retention to your compliance policy.
- MongoDB is external and must be selected, configured and load-tested.
- The OIDC provider is external; production realm/client configuration and claim mapping must match the Spring JWT converter.
- VPC CNI network policy enforcement is enabled in standard mode. Evaluate strict startup enforcement only after adding and testing policies for CoreDNS, Pod Identity and every required dependency.
- SNS/ChatOps routing for CloudWatch and Alertmanager alerts must be connected.
- Pricing verification, payment provider production integration, ownership-scoped booking APIs and end-to-end browser tests remain earlier-phase application hardening.
- Run Terraform, Helm, Kustomize and application validation in CI and in a non-production AWS account before any production apply.
