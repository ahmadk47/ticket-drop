--liquibase formatted sql

--changeset ahmadk47:006-integration-log-attempts
ALTER TABLE TD_INTEGRATION_LOG ADD COLUMN attempts INT NOT NULL DEFAULT 1;
ALTER TABLE TD_INTEGRATION_LOG ALTER COLUMN channel TYPE VARCHAR(100);
