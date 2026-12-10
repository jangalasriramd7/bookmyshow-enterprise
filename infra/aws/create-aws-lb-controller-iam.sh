#!/usr/bin/env bash
set -euo pipefail
: "${AWS_REGION:?}"
: "${AWS_ACCOUNT_ID:?}"
: "${EKS_OIDC_PROVIDER_ARN:?}"
: "${EKS_OIDC_ISSUER_URL:?}"
: "${AWS_LB_CONTROLLER_VERSION:?Set a pinned AWS Load Balancer Controller release, e.g. v2.x.y}"
: "${EKS_CLUSTER_NAME:?}"
command -v aws >/dev/null
command -v curl >/dev/null
command -v jq >/dev/null

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
curl -fsSL   "https://raw.githubusercontent.com/kubernetes-sigs/aws-load-balancer-controller/${AWS_LB_CONTROLLER_VERSION}/docs/install/iam_policy.json"   -o "${tmp}/policy.json"
policy_name="AWSLoadBalancerController-${AWS_LB_CONTROLLER_VERSION}"
policy_arn="arn:aws:iam::${AWS_ACCOUNT_ID}:policy/${policy_name}"
if ! aws iam get-policy --policy-arn "$policy_arn" >/dev/null 2>&1; then
  aws iam create-policy --policy-name "$policy_name" --policy-document "file://${tmp}/policy.json" >/dev/null
fi
issuer="${EKS_OIDC_ISSUER_URL#https://}"
jq -n --arg provider "$EKS_OIDC_PROVIDER_ARN" --arg issuer "$issuer" '{
  Version:"2012-10-17",
  Statement:[{
    Effect:"Allow", Action:"sts:AssumeRoleWithWebIdentity",
    Principal:{Federated:$provider},
    Condition:{
      StringEquals:{
        ($issuer + ":aud"):"sts.amazonaws.com",
        ($issuer + ":sub"):"system:serviceaccount:kube-system:aws-load-balancer-controller"
      }
    }
  }]
}' > "${tmp}/trust.json"
role_name="bms-${EKS_CLUSTER_NAME}-aws-lb-controller"
if ! aws iam get-role --role-name "$role_name" >/dev/null 2>&1; then
  aws iam create-role --role-name "$role_name" --assume-role-policy-document "file://${tmp}/trust.json" >/dev/null
else
  aws iam update-assume-role-policy --role-name "$role_name" --policy-document "file://${tmp}/trust.json"
fi
aws iam attach-role-policy --role-name "$role_name" --policy-arn "$policy_arn"
aws iam get-role --role-name "$role_name" --query Role.Arn --output text
