-- +goose Up
-- One shared list of places per pair (PRD 03, spec Decisions #12, #26). A
-- place belongs to the pair, so unlinking leaves it unreachable.
CREATE TABLE places (
    id CHAR(36) NOT NULL,
    pair_id CHAR(36) NOT NULL,
    name VARCHAR(40) NOT NULL,
    latitude DOUBLE NOT NULL,
    longitude DOUBLE NOT NULL,
    radius_m INT NOT NULL DEFAULT 150,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_places_pair_id (pair_id),
    CONSTRAINT fk_places_pair_id FOREIGN KEY (pair_id) REFERENCES pairs (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Messages waiting for a phone: arrive/leave and low-battery alerts, and a
-- live request. Deleted once the phone acknowledges them; this is a mailbox,
-- not a log (spec Decisions #14, #20).
CREATE TABLE inbox (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id CHAR(36) NOT NULL,
    kind VARCHAR(20) NOT NULL,
    body VARCHAR(255) NOT NULL DEFAULT '',
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    INDEX idx_inbox_user_id (user_id, id),
    CONSTRAINT fk_inbox_user_id FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- +goose Down
DROP TABLE inbox;
DROP TABLE places;