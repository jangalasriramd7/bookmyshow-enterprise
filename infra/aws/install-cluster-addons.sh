#!/usr/bin/env bash
set -euo pipefail
: "${AWS_REGION:?}"
: "${EKS_CLUSTER_NAME:?}"
: "${VPC_ID:?}"
: "${EXTERNAL_SECRETS_ROLE_ARN:?}"
: "${AWS_LB_CONTROLLER_ROLE_ARN:?}"
: "${ENVIRONMENT:?}"
: "${EXTERNAL_SECRETS_CHART_VERSION:?}"
: "${AWS_LB_CONTROLLER_CHART_VERSION:?}"
: "${PROMETHEUS_STACK_CHART_VERSION:?}"
: "${OTEL_CHART_VERSION:?}"
: "${METRICS_SERVER_CHART_VERSION:?}"
command -v kubectl >/dev/null
command -v helm >/dev/null

kubectl create namespace bms --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f infra/k8s/base/namespace.yaml
kubectl create namespace external-secrets --dry-run=client -o yaml | kubectl apply -f -
kubectl create namespace observability --dry-run=client -o yaml | kubectl apply -f -
kubectl create namespace amazon-cloudwatch --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f infra/k8s/platform/storage-class-gp3.yaml

helm repo add external-secrets https://charts.external-secrets.io
helm repo add eks https://aws.github.io/eks-charts
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm repo add open-telemetry https://open-telemetry.github.io/opentelemetry-helm-charts
helm repo add metrics-server https://kubernetes-sigs.github.io/metrics-server/
helm repo update

kubectl create serviceaccount external-secrets -n external-secrets --dry-run=client -o yaml | kubectl apply -f -
kubectl annotate serviceaccount external-secrets -n external-secrets eks.amazonaws.com/role-arn="$EXTERNAL_SECRETS_ROLE_ARN" --overwrite
helm upgrade --install external-secrets external-secrets/external-secrets --namespace external-secrets --version "$EXTERNAL_SECRETS_CHART_VERSION" --set installCRDs=true --set serviceAccount.create=false --set serviceAccount.name=external-secrets --wait

kubectl apply -f infra/k8s/platform/cluster-secret-store.yaml
kubectl apply -f "infra/k8s/overlays/${ENVIRONMENT}/external-secrets.yaml"
sed "s/ENV_PLACEHOLDER/${ENVIRONMENT}/g" infra/observability/grafana-admin-external-secret.yaml | kubectl apply -f -
kubectl wait --for=condition=Ready clustersecretstore/bms-aws-secretsmanager --timeout=180s
kubectl wait --for=condition=Ready externalsecret/grafana-admin -n observability --timeout=180s

kubectl create serviceaccount aws-load-balancer-controller -n kube-system --dry-run=client -o yaml | kubectl apply -f -
kubectl annotate serviceaccount aws-load-balancer-controller -n kube-system eks.amazonaws.com/role-arn="$AWS_LB_CONTROLLER_ROLE_ARN" --overwrite
helm upgrade --install aws-load-balancer-controller eks/aws-load-balancer-controller --namespace kube-system --version "$AWS_LB_CONTROLLER_CHART_VERSION" --set clusterName="$EKS_CLUSTER_NAME" --set region="$AWS_REGION" --set vpcId="$VPC_ID" --set serviceAccount.create=false --set serviceAccount.name=aws-load-balancer-controller --wait

helm upgrade --install metrics-server metrics-server/metrics-server --namespace kube-system --version "$METRICS_SERVER_CHART_VERSION" --wait
helm upgrade --install kube-prometheus-stack prometheus-community/kube-prometheus-stack --namespace observability --version "$PROMETHEUS_STACK_CHART_VERSION" --values infra/observability/kube-prometheus-stack-values.yaml --wait
sed "s/REGION_PLACEHOLDER/${AWS_REGION}/g" infra/observability/otel-collector-configmap.yaml | kubectl apply -f -
kubectl apply -f infra/observability/grafana-dashboard-configmap.yaml
otel_values="$(mktemp)"
trap 'rm -f "$otel_values"' EXIT
sed "s/REGION_PLACEHOLDER/${AWS_REGION}/g" infra/observability/otel-collector-values.yaml > "$otel_values"
helm upgrade --install otel-collector open-telemetry/opentelemetry-collector --namespace observability --version "$OTEL_CHART_VERSION" --values "$otel_values" --wait
kubectl apply -f infra/observability/bms-service-monitors.yaml
kubectl apply -f infra/observability/bms-alert-rules.yaml
kubectl apply -f infra/observability/fluent-bit-configmap.yaml
sed -e "s/REPLACE_CLUSTER_NAME/${EKS_CLUSTER_NAME}/g" -e "s/REGION_PLACEHOLDER/${AWS_REGION}/g" infra/observability/fluent-bit-daemonset.yaml | kubectl apply -f -

echo "Cluster add-ons installed. Apply the selected BMS overlay after validating its runtime config and ingress certificate."
