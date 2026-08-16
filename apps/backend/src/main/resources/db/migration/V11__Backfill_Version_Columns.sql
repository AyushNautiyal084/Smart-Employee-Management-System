-- ============================================================================
-- V11: Backfill @Version columns
-- ----------------------------------------------------------------------------
-- Every entity extends BaseEntity which declares a JPA @Version column
-- (`version BIGINT`).  The master-data seed (V9) inserts rows without setting
-- `version`, leaving it NULL in the database.  Hibernate's optimistic locking
-- cannot increment a NULL version -- it calls `current.longValue()` during an
-- UPDATE flush and throws NullPointerException (VersionGeneration.generate).
--
-- This migration backfills every NULL version in the public schema with the
-- initial value 0, which is what Hibernate would have assigned on INSERT.
-- A DO block is used instead of hard-coding table names so the fix also covers
-- any table (including future archive partitions) that carries a version
-- column.  Idempotent: rows already having a version are untouched.
-- ============================================================================

DO $$
DECLARE
    r record;
BEGIN
    FOR r IN
        SELECT table_name
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND column_name = 'version'
    LOOP
        EXECUTE format('UPDATE %I SET version = 0 WHERE version IS NULL', r.table_name);
    END LOOP;
END $$;
