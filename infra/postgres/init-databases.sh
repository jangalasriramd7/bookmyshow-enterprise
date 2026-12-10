#!/bin/bash
set -e
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<-EOSQL
  CREATE DATABASE bms_booking OWNER bms;
  CREATE DATABASE bms_payment OWNER bms;
  CREATE DATABASE bms_catalog OWNER bms;
EOSQL
