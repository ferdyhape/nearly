-- +goose Up
-- Accounts sign in with Google or email + password (spec Decision #62).
-- Accounts from before this migration have no email and cannot sign in again.
ALTER TABLE users
    MODIFY recovery_key_hash CHAR(64) NULL,
    ADD COLUMN email VARCHAR(254) NULL,
    ADD COLUMN password_hash VARCHAR(100) NULL,
    ADD COLUMN google_sub VARCHAR(64) NULL,
    ADD UNIQUE KEY uk_users_email (email),
    ADD UNIQUE KEY uk_users_google_sub (google_sub);

-- One pending code per email and purpose ("signup" or "reset"). The sign-up
-- password hash waits here until the code is confirmed.
CREATE TABLE email_codes (
    email VARCHAR(254) NOT NULL,
    purpose VARCHAR(10) NOT NULL,
    code_hash CHAR(64) NOT NULL,
    password_hash VARCHAR(100) NULL,
    attempts INT NOT NULL DEFAULT 0,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (email, purpose)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- +goose Down
DROP TABLE email_codes;
ALTER TABLE users
    DROP INDEX uk_users_google_sub,
    DROP INDEX uk_users_email,
    DROP COLUMN google_sub,
    DROP COLUMN password_hash,
    DROP COLUMN email;
