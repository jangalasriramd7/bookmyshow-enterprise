ALTER TABLE show_seat_inventory ALTER COLUMN show_id TYPE VARCHAR(64) USING show_id::text;
