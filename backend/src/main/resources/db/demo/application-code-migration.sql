-- Runs before Hibernate schema update for the demo PostgreSQL profile.
-- A new database has no applications table yet; Hibernate creates it from the JPA mapping.
DO $$
DECLARE
    maximum_existing_number BIGINT;
BEGIN
    IF to_regclass('public.applications') IS NULL THEN
        RETURN;
    END IF;

    ALTER TABLE applications ADD COLUMN IF NOT EXISTS application_code VARCHAR(32);

    SELECT COALESCE(MAX((substring(application_code FROM '^APP-[0-9]{4}-([0-9]{6,})$'))::BIGINT), 0)
    INTO maximum_existing_number
    FROM applications
    WHERE application_code IS NOT NULL;

    WITH missing_codes AS (
        SELECT id, ROW_NUMBER() OVER (ORDER BY created_at ASC, id ASC) AS sequence_number
        FROM applications
        WHERE application_code IS NULL
    )
    UPDATE applications application
    SET application_code = 'APP-2026-' || LPAD(
            (maximum_existing_number + missing_codes.sequence_number)::TEXT,
            6,
            '0'
    )
    FROM missing_codes
    WHERE application.id = missing_codes.id;

    IF EXISTS (SELECT 1 FROM applications WHERE application_code IS NULL) THEN
        RAISE EXCEPTION 'application_code backfill did not complete';
    END IF;

    CREATE UNIQUE INDEX IF NOT EXISTS ux_applications_application_code
            ON applications (application_code);
    ALTER TABLE applications ALTER COLUMN application_code SET NOT NULL;
END $$;@@
