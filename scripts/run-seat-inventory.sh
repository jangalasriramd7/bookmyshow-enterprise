#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../services/seat-inventory-service"
mvn spring-boot:run
