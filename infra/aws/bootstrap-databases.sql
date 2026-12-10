-- Reference SQL for database-per-service ownership.
-- Prefer infra/aws/bootstrap-databases.sh, which creates unique random app passwords
-- and stores them in AWS Secrets Manager without printing them.
CREATE DATABASE bms_inventory;
CREATE DATABASE bms_booking;
CREATE DATABASE bms_payment;
CREATE DATABASE bms_catalog;
