-- =====================================================================
-- SEMS — PostgreSQL init script
--
-- Runs ONCE by the official postgres image on first volume creation
-- (files in /docker-entrypoint-initdb.d execute alphabetically before
-- the server accepts connections).
--
-- Application schema and seed data are owned by Flyway migrations
-- (apps/backend/src/main/resources/db/migration). Keep this file small,
-- idempotent, and additive only — it must never conflict with Flyway.
-- =====================================================================

-- Extensions used by the application (V1__Initial_Schema.sql also creates
-- uuid-ossp; declaring it here is harmless and makes the DB self-sufficient
-- for future tooling).
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
