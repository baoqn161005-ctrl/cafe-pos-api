-- Review existing constraints and indexes before applying this migration.
SELECT conname, pg_get_constraintdef(oid)
FROM pg_constraint
WHERE conrelid = 'shifts'::regclass;

SELECT indexname, indexdef
FROM pg_indexes
WHERE tablename = 'shifts';

-- Remove UNIQUE constraints whose key is exactly (shift_date, shift_type).
-- This also handles Hibernate-generated constraint names.
DO $$
DECLARE
    old_constraint RECORD;
BEGIN
    FOR old_constraint IN
        SELECT c.conname
        FROM pg_constraint c
        WHERE c.conrelid = 'shifts'::regclass
          AND c.contype = 'u'
          AND (
              SELECT array_agg(a.attname::text ORDER BY key_column.ordinality)
              FROM unnest(c.conkey) WITH ORDINALITY AS key_column(attnum, ordinality)
              JOIN pg_attribute a
                ON a.attrelid = c.conrelid AND a.attnum = key_column.attnum
          ) = ARRAY['shift_date', 'shift_type']::text[]
    LOOP
        EXECUTE format('ALTER TABLE shifts DROP CONSTRAINT %I', old_constraint.conname);
    END LOOP;
END $$;

-- Remove any standalone unique index over the old two-column key.
DO $$
DECLARE
    old_index RECORD;
BEGIN
    FOR old_index IN
        SELECT index_namespace.nspname AS schema_name, index_class.relname AS index_name
        FROM pg_index i
        JOIN pg_class index_class ON index_class.oid = i.indexrelid
        JOIN pg_namespace index_namespace ON index_namespace.oid = index_class.relnamespace
        WHERE i.indrelid = 'shifts'::regclass
          AND i.indisunique
          AND i.indpred IS NULL
          AND i.indnkeyatts = 2
          AND NOT EXISTS (
              SELECT 1 FROM pg_constraint c WHERE c.conindid = i.indexrelid
          )
          AND (
              SELECT array_agg(a.attname::text ORDER BY index_column.ordinality)
              FROM unnest(i.indkey::smallint[]) WITH ORDINALITY AS index_column(attnum, ordinality)
              JOIN pg_attribute a
                ON a.attrelid = i.indrelid AND a.attnum = index_column.attnum
              WHERE index_column.ordinality <= i.indnkeyatts
          ) = ARRAY['shift_date', 'shift_type']::text[]
    LOOP
        EXECUTE format('DROP INDEX %I.%I', old_index.schema_name, old_index.index_name);
    END LOOP;
END $$;

-- Keep compatibility with the known application index name.
DROP INDEX IF EXISTS uq_shift_date_type;

-- Existing rows receive session number 1.
ALTER TABLE shifts
    ADD COLUMN IF NOT EXISTS session_number INT NOT NULL DEFAULT 1;

CREATE UNIQUE INDEX IF NOT EXISTS uq_shift_date_type_session
    ON shifts (shift_date, shift_type, session_number);

-- Keep at most one OPEN shift across the whole shop.
CREATE UNIQUE INDEX IF NOT EXISTS uq_one_open_shift
    ON shifts (status) WHERE status = 'OPEN';
