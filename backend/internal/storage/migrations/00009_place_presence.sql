-- +goose Up
-- Last arrive/leave a user reported for a place, so a repeated event (for
-- example a geofence re-registered while the phone is inside) is not sent to
-- the partner twice. Only the latest state is kept, no history.
CREATE TABLE place_presence (
    user_id CHAR(36) NOT NULL,
    place_id CHAR(36) NOT NULL,
    event VARCHAR(10) NOT NULL,
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_id, place_id)
);

-- +goose Down
DROP TABLE place_presence;
