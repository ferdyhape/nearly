package storage

import (
	"context"
	"database/sql"
	"errors"
	"time"
)

// Errors returned by PairingStore; callers map these to HTTP responses.
var (
	ErrNotFound        = errors.New("storage: not found")
	ErrLinkCodeUsed    = errors.New("storage: link code already used")
	ErrLinkCodeExpired = errors.New("storage: link code expired")
	ErrAlreadyPaired   = errors.New("storage: user already paired")
	ErrSelfPair        = errors.New("storage: cannot redeem your own link code")
)

// PairingStore holds the queries for the Pairing & Account module (PRD 01):
// accounts, devices, link codes, and pairs.
type PairingStore struct {
	db *sql.DB
}

// NewPairingStore builds a PairingStore over an open database connection.
func NewPairingStore(db *sql.DB) *PairingStore {
	return &PairingStore{db: db}
}

// CreateUser inserts a new, unpaired user with its recovery key hash.
func (s *PairingStore) CreateUser(ctx context.Context, userID, recoveryKeyHash string) error {
	_, err := s.db.ExecContext(ctx,
		`INSERT INTO users (id, recovery_key_hash) VALUES (?, ?)`,
		userID, recoveryKeyHash)
	return err
}

// CreateDevice inserts a device, identified later by its token hash.
func (s *PairingStore) CreateDevice(ctx context.Context, deviceID, userID, tokenHash string) error {
	_, err := s.db.ExecContext(ctx,
		`INSERT INTO devices (id, user_id, token_hash) VALUES (?, ?, ?)`,
		deviceID, userID, tokenHash)
	return err
}

// UserIDByDeviceTokenHash resolves an authenticated request's device token
// hash to the user it belongs to.
func (s *PairingStore) UserIDByDeviceTokenHash(ctx context.Context, tokenHash string) (string, error) {
	var userID string
	err := s.db.QueryRowContext(ctx,
		`SELECT user_id FROM devices WHERE token_hash = ?`, tokenHash).Scan(&userID)
	if errors.Is(err, sql.ErrNoRows) {
		return "", ErrNotFound
	}
	return userID, err
}

// PairIDForUser returns the user's current pair, or ErrNotFound if the user
// is not paired (or does not exist).
func (s *PairingStore) PairIDForUser(ctx context.Context, userID string) (string, error) {
	var pairID sql.NullString
	err := s.db.QueryRowContext(ctx,
		`SELECT pair_id FROM users WHERE id = ?`, userID).Scan(&pairID)
	if errors.Is(err, sql.ErrNoRows) {
		return "", ErrNotFound
	}
	if err != nil {
		return "", err
	}
	if !pairID.Valid {
		return "", ErrNotFound
	}
	return pairID.String, nil
}

// CreateLinkCode inserts a new, unused link code for userID.
func (s *PairingStore) CreateLinkCode(ctx context.Context, codeHash, userID string, expiresAt time.Time) error {
	_, err := s.db.ExecContext(ctx,
		`INSERT INTO link_codes (code_hash, user_id, expires_at) VALUES (?, ?, ?)`,
		codeHash, userID, expiresAt)
	return err
}

// RedeemLinkCode links the code's creator and the redeeming user into a new
// pair with id pairID, inside one transaction so a code is never usable
// twice and a user is never linked into two pairs at once.
func (s *PairingStore) RedeemLinkCode(ctx context.Context, codeHash, redeemerUserID, pairID string) error {
	tx, err := s.db.BeginTx(ctx, nil)
	if err != nil {
		return err
	}
	defer func() { _ = tx.Rollback() }()

	var creatorUserID string
	var expiresAt time.Time
	var usedAt sql.NullTime
	err = tx.QueryRowContext(ctx,
		`SELECT user_id, expires_at, used_at FROM link_codes WHERE code_hash = ? FOR UPDATE`,
		codeHash).Scan(&creatorUserID, &expiresAt, &usedAt)
	if errors.Is(err, sql.ErrNoRows) {
		return ErrNotFound
	}
	if err != nil {
		return err
	}
	if usedAt.Valid {
		return ErrLinkCodeUsed
	}
	if time.Now().After(expiresAt) {
		return ErrLinkCodeExpired
	}
	if creatorUserID == redeemerUserID {
		return ErrSelfPair
	}

	for _, userID := range [2]string{creatorUserID, redeemerUserID} {
		var existing sql.NullString
		if err := tx.QueryRowContext(ctx,
			`SELECT pair_id FROM users WHERE id = ? FOR UPDATE`, userID).Scan(&existing); err != nil {
			return err
		}
		if existing.Valid {
			return ErrAlreadyPaired
		}
	}

	if _, err := tx.ExecContext(ctx, `INSERT INTO pairs (id) VALUES (?)`, pairID); err != nil {
		return err
	}
	if _, err := tx.ExecContext(ctx,
		`UPDATE users SET pair_id = ? WHERE id IN (?, ?)`, pairID, creatorUserID, redeemerUserID); err != nil {
		return err
	}
	if _, err := tx.ExecContext(ctx,
		`UPDATE link_codes SET used_at = ? WHERE code_hash = ?`, time.Now(), codeHash); err != nil {
		return err
	}

	return tx.Commit()
}
