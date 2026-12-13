-- +goose Up
-- The FCM registration token of a user's phone, used only to wake it so it
-- pulls its inbox (spec Decision #7). One token per user; a newer one replaces
-- the older. The wake-up message carries no content.
CREATE TABLE push_tokens (
    user_id CHAR(36) NOT NULL,
    token VARCHAR(512) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id),
    CONSTRAINT fk_push_tokens_user_id FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- +goose Down
DROP TABLE push_tokens;
