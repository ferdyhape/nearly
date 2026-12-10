-- +goose Up
-- Pause sharing (PRD 08) and the live session window (PRD 04). A live
-- request only moves live_until forward; nothing records who asked or when
-- (spec Decisions #14, #20).
ALTER TABLE users
    ADD COLUMN paused TINYINT(1) NOT NULL DEFAULT 0,
    ADD COLUMN paused_until TIMESTAMP NULL,
    ADD COLUMN live_until TIMESTAMP(3) NULL;

-- +goose Down
ALTER TABLE users
    DROP COLUMN live_until,
    DROP COLUMN paused_until,
    DROP COLUMN paused;