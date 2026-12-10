#!/usr/bin/env bash
set -euo pipefail
# Creates one least-privilege login/database per service and publishes JSON secrets for External Secrets Operator.
: "${AWS_REGION:?set AWS_REGION}"
: "${ENVIRONMENT:?set ENVIRONMENT (dev|qa|staging|prod)}"
: "${DB_HOST:?set DB_HOST to the private RDS endpoint}"
: "${DB_MASTER_SECRET_ARN:?set DB_MASTER_SECRET_ARN from Terraform output/Secrets Manager}"
: "${MONGODB_URI:?set MONGODB_URI for MongoDB Atlas or DocumentDB}"
command -v aws >/dev/null
command -v jq >/dev/null
command -v psql >/dev/null
command -v openssl >/dev/null

master="$(aws secretsmanager get-secret-value --region "$AWS_REGION" --secret-id "$DB_MASTER_SECRET_ARN" --query SecretString --output text)"
admin_user="$(jq -r .username <<<"$master")"
admin_password="$(jq -r .password <<<"$master")"
export PGHOST="$DB_HOST" PGPORT=5432 PGUSER="$admin_user" PGPASSWORD="$admin_password" PGSSLMODE=require

publish_secret() {
  local name="$1" value="$2"
  if aws secretsmanager describe-secret --region "$AWS_REGION" --secret-id "$name" >/dev/null 2>&1; then
    aws secretsmanager put-secret-value --region "$AWS_REGION" --secret-id "$name" --secret-string "$value" >/dev/null
  else
    aws secretsmanager create-secret --region "$AWS_REGION" --name "$name" --secret-string "$value" >/dev/null
  fi
}

for service in seat-inventory booking payment catalog; do
  case "$service" in
    seat-inventory) db=bms_inventory; user=bms_inventory_app ;;
    booking) db=bms_booking; user=bms_booking_app ;;
    payment) db=bms_payment; user=bms_payment_app ;;
    catalog) db=bms_catalog; user=bms_catalog_app ;;
  esac
  password="$(openssl rand -hex 32)"
  psql -v ON_ERROR_STOP=1 -d postgres -v app_user="$user" -v app_password="$password" -v db_name="$db" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'app_user', :'app_password')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'app_user') \gexec
SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L', :'app_user', :'app_password') \gexec
SELECT format('CREATE DATABASE %I OWNER %I', :'db_name', :'app_user')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'db_name') \gexec
SELECT format('ALTER DATABASE %I OWNER TO %I', :'db_name', :'app_user') \gexec
SQL
  jdbc="jdbc:postgresql://${DB_HOST}:5432/${db}?sslmode=require"
  payload="$(jq -n --arg url "$jdbc" --arg username "$user" --arg password "$password"     '{ "jdbc-url":$url, username:$username, password:$password }')"
  publish_secret "bms/${ENVIRONMENT}/${service}-db" "$payload"
  unset password payload
done

mongo_payload="$(jq -n --arg uri "$MONGODB_URI" '{MONGODB_URI:$uri}')"
publish_secret "bms/${ENVIRONMENT}/catalog-mongo" "$mongo_payload"
webhook="$(openssl rand -hex 32)"
publish_secret "bms/${ENVIRONMENT}/payment-provider" "$(jq -n --arg v "$webhook" '{PAYMENT_WEBHOOK_SECRET:$v}')"
internal="$(openssl rand -hex 48)"
publish_secret "bms/${ENVIRONMENT}/internal" "$(jq -n --arg v "$internal" '{INTERNAL_API_KEY:$v}')"
grafana_password="$(openssl rand -hex 32)"
publish_secret "bms/${ENVIRONMENT}/grafana" "$(jq -n --arg u "bms-admin" --arg p "$grafana_password" '{ "admin-user":$u, "admin-password":$p }')"
unset master admin_password webhook internal grafana_password PGPASSWORD PGUSER
echo "Database users and application secrets created for ${ENVIRONMENT}. Secret values were not printed."
