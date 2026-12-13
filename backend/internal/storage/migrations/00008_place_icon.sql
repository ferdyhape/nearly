-- +goose Up
-- Optional icon of a place (spec Decision #58): a short key from a fixed list
-- validated by the server. NULL means no icon was chosen.
ALTER TABLE places
    ADD COLUMN icon VARCHAR(20) NULL;

-- +goose Down
ALTER TABLE places
    DROP COLUMN icon;
