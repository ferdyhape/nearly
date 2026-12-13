package storage

import (
	"context"
	"database/sql"
	"errors"
	"time"

	"github.com/go-sql-driver/mysql"
)

// ErrEmailTaken is returned when an email or Google id already belongs to an account.
var ErrEmailTaken = errors.New("storage: email or google account already used")

// User is the sign-in side of an account.
type User struct {
	ID           string
	Email        string
	PasswordHash string
	GoogleSub    string
}

// EmailCode is a pending 6-digit code (spec Decision #62).
type EmailCode struct {
	CodeHash     string
	PasswordHash string
	Attempts     int
	ExpiresAt    time.Time
	CreatedAt    time.Time
}

// CreateIdentityUser inserts a user that signs in with email and/or Google.
// Empty strings are stored as NULL.
func (s *PairingStore) CreateIdentityUser(ctx context.Context, userID, email, passwordHash, googleSub string) error {
	_, err := s.db.ExecContext(ctx,
		`INSERT INTO users (id, email, password_hash, google_sub) VALUES (?, ?, ?, ?)`,
		userID, nullable(email), nullable(passwordHash), nullable(googleSub))
	if isDuplicate(err) {
		return ErrEmailTaken
	}
	return err
}

// UserByEmail finds a user by (lower-cased) email.
func (s *PairingStore) UserByEmail(ctx context.Context, email string) (User, error) {
	return s.queryUser(ctx, `WHERE email = ?`, email)
}

// UserByGoogleSub finds a user by Google subject id.
func (s *PairingStore) UserByGoogleSub(ctx context.Context, sub string) (User, error) {
	return s.queryUser(ctx, `WHERE google_sub = ?`, sub)
}

// UserByID finds a user by id.
func (s *PairingStore) UserByID(ctx context.Context, id string) (User, error) {
	return s.queryUser(ctx, `WHERE id = ?`, id)
}

func (s *PairingStore) queryUser(ctx context.Context, where string, arg any) (User, error) {
	var u User
	var email, hash, sub sql.NullString
	err := s.db.QueryRowContext(ctx,
		`SELECT id, email, password_hash, google_sub FROM users `+where, arg).Scan(&u.ID, &email, &hash, &sub)
	if errors.Is(err, sql.ErrNoRows) {
		return User{}, ErrNotFound
	}
	u.Email, u.PasswordHash, u.GoogleSub = email.String, hash.String, sub.String
	return u, err
}

// LinkGoogle attaches a Google id (and the email, if the account has none) to a user.
func (s *PairingStore) LinkGoogle(ctx context.Context, userID, sub, email string) error {
	_, err := s.db.ExecContext(ctx,
		`UPDATE users SET google_sub = ?, email = COALESCE(email, ?) WHERE id = ?`, sub, nullable(email), userID)
	if isDuplicate(err) {
		return ErrEmailTaken
	}
	return err
}

// SetPassword replaces a user's password hash.
func (s *PairingStore) SetPassword(ctx context.Context, userID, hash string) error {
	_, err := s.db.ExecContext(ctx, `UPDATE users SET password_hash = ? WHERE id = ?`, hash, userID)
	return err
}

// DeleteDevices signs out every phone of a user.
func (s *PairingStore) DeleteDevices(ctx context.Context, userID string) error {
	_, err := s.db.ExecContext(ctx, `DELETE FROM devices WHERE user_id = ?`, userID)
	return err
}

// DeleteDevice signs out the phone that holds this token.
func (s *PairingStore) DeleteDevice(ctx context.Context, tokenHash string) error {
	_, err := s.db.ExecContext(ctx, `DELETE FROM devices WHERE token_hash = ?`, tokenHash)
	return err
}

// PutEmailCode stores (or replaces) the pending code for an email and purpose.
func (s *PairingStore) PutEmailCode(ctx context.Context, email, purpose, codeHash, passwordHash string, expiresAt time.Time) error {
	_, err := s.db.ExecContext(ctx, `
		INSERT INTO email_codes (email, purpose, code_hash, password_hash, expires_at)
		VALUES (?, ?, ?, ?, ?)
		ON DUPLICATE KEY UPDATE code_hash = VALUES(code_hash), password_hash = VALUES(password_hash),
			attempts = 0, expires_at = VALUES(expires_at), created_at = CURRENT_TIMESTAMP`,
		email, purpose, codeHash, nullable(passwordHash), expiresAt)
	return err
}

// EmailCodeFor reads the pending code, or ErrNotFound.
func (s *PairingStore) EmailCodeFor(ctx context.Context, email, purpose string) (EmailCode, error) {
	var c EmailCode
	var hash sql.NullString
	err := s.db.QueryRowContext(ctx,
		`SELECT code_hash, password_hash, attempts, expires_at, created_at FROM email_codes WHERE email = ? AND purpose = ?`,
		email, purpose).Scan(&c.CodeHash, &hash, &c.Attempts, &c.ExpiresAt, &c.CreatedAt)
	if errors.Is(err, sql.ErrNoRows) {
		return EmailCode{}, ErrNotFound
	}
	c.PasswordHash = hash.String
	return c, err
}

// AddEmailCodeAttempt counts one wrong guess.
func (s *PairingStore) AddEmailCodeAttempt(ctx context.Context, email, purpose string) error {
	_, err := s.db.ExecContext(ctx,
		`UPDATE email_codes SET attempts = attempts + 1 WHERE email = ? AND purpose = ?`, email, purpose)
	return err
}

// DeleteEmailCode removes a used or dead code.
func (s *PairingStore) DeleteEmailCode(ctx context.Context, email, purpose string) error {
	_, err := s.db.ExecContext(ctx, `DELETE FROM email_codes WHERE email = ? AND purpose = ?`, email, purpose)
	return err
}

func nullable(s string) any {
	if s == "" {
		return nil
	}
	return s
}

// isDuplicate reports a MySQL duplicate-key error (1062).
func isDuplicate(err error) bool {
	var me *mysql.MySQLError
	return errors.As(err, &me) && me.Number == 1062
}
