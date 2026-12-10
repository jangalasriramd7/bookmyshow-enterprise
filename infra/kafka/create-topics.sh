#!/usr/bin/env bash
set -euo pipefail
BOOTSTRAP="${1:-localhost:9092}"
for topic in seat-inventory.events catalog.events payment.events booking.events; do
  docker exec bms-kafka /opt/kafka/bin/kafka-topics.sh \
    --bootstrap-server "$BOOTSTRAP" --create --if-not-exists \
    --topic "$topic" --partitions 6 --replication-factor 1
done
