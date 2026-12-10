ALTER TABLE booking ALTER COLUMN show_id TYPE VARCHAR(64) USING show_id::text;
