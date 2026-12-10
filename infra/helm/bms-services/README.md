# BMS backend Helm chart

The chart renders the four Spring Boot services, ClusterIP services, service accounts, HPA, PodDisruptionBudgets, runtime ConfigMap and ALB Ingress.

The chart expects the `bms` namespace and External Secrets Operator-managed Secrets to exist first. Create the namespace and secrets using `infra/aws/install-cluster-addons.sh` and the selected `infra/k8s/overlays/<environment>/external-secrets.yaml`.

Example:

```bash
helm lint infra/helm/bms-services
helm template bms infra/helm/bms-services \
  --namespace bms \
  -f infra/helm/bms-services/values-dev.yaml
helm upgrade --install bms infra/helm/bms-services \
  --namespace bms \
  -f infra/helm/bms-services/values-dev.yaml
```

Replace the MSK bootstrap address, OIDC issuer, Redis endpoint, CORS origin, ACM certificate and immutable image tags before installation. AWS Pod Identity associations must exist for service accounts `seat-inventory`, `booking`, `payment` and `catalog`.

Kustomize environment overlays are also provided under `infra/k8s/overlays/`; use one deployment approach per environment, not both simultaneously.
