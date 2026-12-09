-- +goose Up
-- Append-only positions (PRD 02). pair_id is written at insert time and never
-- derived later from a user's current pair, so a point always stays with the
-- pair it was recorded for. Rows are removed once older than the pair's
-- retention setting (spec Decisions #4, #9, #15).
CREATE TABLE location_points (
    id BIGINT NOT NULL AUTO_INCREMENT,
    pair_id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    accuracy_m FLOAT NOT NULL,
    recorded_at TIMESTAMP(3) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    -- Lets the phone resend a batch after a dropped connection (F6) without
    -- creating duplicates.
    UNIQUE KEY uk_location_points_user_recorded (user_id, recorded_at),
    INDEX idx_location_points_pair_user_recorded (pair_id, user_id, recorded_at),
    CONSTRAINT fk_location_points_pair_id FOREIGN KEY (pair_id) REFERENCES pairs (id),
    CONSTRAINT fk_location_points_user_id FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- +goose Down
DROP TABLE location_points;
