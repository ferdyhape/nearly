-- +goose Up
-- Per-account settings (PRD 09): which alerts a user wants to receive and the
-- battery level at which their own partner is warned about them.
ALTER TABLE users
    ADD COLUMN notify_arrive TINYINT(1) NOT NULL DEFAULT 1,
    ADD COLUMN notify_leave TINYINT(1) NOT NULL DEFAULT 1,
    ADD COLUMN notify_battery TINYINT(1) NOT NULL DEFAULT 1,
    ADD COLUMN notify_live TINYINT(1) NOT NULL DEFAULT 1,
    ADD COLUMN low_battery_pct TINYINT UNSIGNED NOT NULL DEFAULT 15;

-- +goose Down
ALTER TABLE users
    DROP COLUMN low_battery_pct,
    DROP COLUMN notify_live,
    DROP COLUMN notify_battery,
    DROP COLUMN notify_leave,
    DROP COLUMN notify_arrive;
