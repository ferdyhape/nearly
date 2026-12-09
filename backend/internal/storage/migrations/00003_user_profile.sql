-- +goose Up
-- Profile (PRD 01 US2, spec Decision #52). display_name is NULL until the
-- user sets it. photo_version is the time of the last photo change in
-- milliseconds, 0 when there is no photo; the photo itself is a file, not a
-- column.
ALTER TABLE users
    ADD COLUMN display_name VARCHAR(30) NULL,
    ADD COLUMN photo_version BIGINT NOT NULL DEFAULT 0;

-- +goose Down
ALTER TABLE users
    DROP COLUMN photo_version,
    DROP COLUMN display_name;
