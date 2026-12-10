#!/usr/bin/env bash
set -euo pipefail
: "${NAMESPACE:=bms}"
: "${DEPLOYMENT:=seat-inventory}"
: "${CONFIRM_CHAOS:=no}"
if [[ "$CONFIRM_CHAOS" != "yes" ]]; then
  echo "Set CONFIRM_CHAOS=yes to delete one pod from ${DEPLOYMENT} in ${NAMESPACE}."
  exit 2
fi
pod="$(kubectl get pods -n "$NAMESPACE" -l "app=${DEPLOYMENT}" -o jsonpath='{.items[0].metadata.name}')"
if [[ -z "$pod" ]]; then echo "No pod found"; exit 1; fi
echo "Deleting one pod: $pod"
kubectl delete pod "$pod" -n "$NAMESPACE"
kubectl rollout status deployment/"$DEPLOYMENT" -n "$NAMESPACE" --timeout=3m
