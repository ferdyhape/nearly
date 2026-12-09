-- +goose Up
CREATE TABLE users (
    id CHAR(36) NOT NULL,
    recovery_key_hash CHAR(64) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_recovery_key_hash (recovery_key_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE pairs (
    id CHAR(36) NOT NULL,
    retention_days INT NOT NULL DEFAULT 30,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    unlinked_at TIMESTAMP NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Append-only: every pair a user has ever been part of, so unlinking and
-- re-pairing with someone new (spec Decision #46) never loses a user's
-- access to an earlier, now-unlinked pair's data (spec Decisions #32, #36).
-- "Is this user currently, actively paired" is answered by joining to
-- pairs.unlinked_at, not by a mutable pair_id on users.
CREATE TABLE pair_members (
    pair_id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (pair_id, user_id),
    INDEX idx_pair_members_user_id (user_id),
    CONSTRAINT fk_pair_members_pair_id FOREIGN KEY (pair_id) REFERENCES pairs (id),
    CONSTRAINT fk_pair_members_user_id FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE devices (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    push_token VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_seen_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_devices_token_hash (token_hash),
    INDEX idx_devices_user_id (user_id),
    CONSTRAINT fk_devices_user_id FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE link_codes (
    code_hash CHAR(64) NOT NULL,
    user_id CHAR(36) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (code_hash),
    INDEX idx_link_codes_user_id (user_id),
    CONSTRAINT fk_link_codes_user_id FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- +goose Down
DROP TABLE link_codes;
DROP TABLE devices;
DROP TABLE pair_members;
DROP TABLE pairs;
DROP TABLE users;
