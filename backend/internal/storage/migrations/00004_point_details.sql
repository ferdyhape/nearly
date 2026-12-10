-- +goose Up
-- Extra facts that travel with a point (PRD 02 address, PRD 05 battery and
-- "phone last used"). address is looked up lazily for displayed points only
-- (spec Decision #42); address_tried stops a failed lookup from repeating.
ALTER TABLE location_points
    ADD COLUMN battery_pct TINYINT UNSIGNED NULL,
    ADD COLUMN last_used_at TIMESTAMP(3) NULL,
    ADD COLUMN address VARCHAR(255) NULL,
    ADD COLUMN address_tried TINYINT(1) NOT NULL DEFAULT 0;

-- +goose Down
ALTER TABLE location_points
    DROP COLUMN address_tried,
    DROP COLUMN address,
    DROP COLUMN last_used_at,
    DROP COLUMN battery_pct;