#!/usr/bin/env bash
set -euo pipefail
: "${MSK_BOOTSTRAP_SERVERS:?set SASL/IAM bootstrap brokers from Terraform output}"
: "${KAFKA_HOME:?set KAFKA_HOME to an Apache Kafka distribution}"
: "${KAFKA_IAM_AUTH_JAR:?set path to aws-msk-iam-auth JAR}"
: "${ENVIRONMENT:?}"
: "${AWS_REGION:?}"
command -v aws >/dev/null
command -v java >/dev/null
[[ -x "${KAFKA_HOME}/bin/kafka-topics.sh" ]]
[[ -f "$KAFKA_IAM_AUTH_JAR" ]]

tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
cat > "${tmp}/client.properties" <<'PROPS'
security.protocol=SASL_SSL
sasl.mechanism=AWS_MSK_IAM
sasl.jaas.config=software.amazon.msk.auth.iam.IAMLoginModule required;
sasl.client.callback.handler.class=software.amazon.msk.auth.iam.IAMClientCallbackHandler
PROPS
export CLASSPATH="${KAFKA_IAM_AUTH_JAR}:${CLASSPATH:-}"
if [[ "$ENVIRONMENT" == "prod" ]]; then
  replication_factor=3
  min_isr=2
else
  replication_factor=2
  min_isr=1
fi
for topic in seat-inventory.events catalog.events payment.events booking.events; do
  "${KAFKA_HOME}/bin/kafka-topics.sh"     --bootstrap-server "$MSK_BOOTSTRAP_SERVERS"     --command-config "${tmp}/client.properties"     --create --if-not-exists --topic "$topic"     --partitions 6 --replication-factor "$replication_factor"     --config "min.insync.replicas=${min_isr}"     --config "unclean.leader.election.enable=false"     --config "retention.ms=604800000"
done
