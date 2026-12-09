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

// UserIDByRecoveryKeyHash resolves a presented recovery key hash to the
// user it belongs to (F5: move to a new phone).
func (s *PairingStore) UserIDByRecoveryKeyHash(ctx context.Context, recoveryKeyHash string) (string, error) {
	var userID string
	err := s.db.QueryRowContext(ctx,
		`SELECT id FROM users WHERE recovery_key_hash = ?`, recoveryKeyHash).Scan(&userID)
	if errors.Is(err, sql.ErrNoRows) {
		return "", ErrNotFound
	}
	return userID, err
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

// Pair is a user's pairing with another user.
type Pair struct {
	ID         string
	UnlinkedAt sql.NullTime
}

// ActivePairForUser returns the user's current, not-yet-unlinked pair, or
// ErrNotFound if the user has no active pair.
func (s *PairingStore) ActivePairForUser(ctx context.Context, userID string) (Pair, error) {
	var p Pair
	err := s.db.QueryRowContext(ctx, `
		SELECT p.id, p.unlinked_at
		FROM pairs p
		JOIN pair_members pm ON pm.pair_id = p.id
		WHERE pm.user_id = ? AND p.unlinked_at IS NULL`,
		userID).Scan(&p.ID, &p.UnlinkedAt)
	if errors.Is(err, sql.ErrNoRows) {
		return Pair{}, ErrNotFound
	}
	return p, err
}

// RedeemLinkCode links the code's creator and the redeeming user into a new
// pair with id pairID, inside one transaction so a code is never usable
// twice and a user is never actively in two pairs at once. Either user may
// already have an unlinked (past) pair; that does not block a new one
// (spec Decision #46).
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
		var activePairID string
		err := tx.QueryRowContext(ctx, `
			SELECT p.id FROM pairs p
			JOIN pair_members pm ON pm.pair_id = p.id
			WHERE pm.user_id = ? AND p.unlinked_at IS NULL
			FOR UPDATE`, userID).Scan(&activePairID)
		if err != nil && !errors.Is(err, sql.ErrNoRows) {
			return err
		}
		if err == nil {
			return ErrAlreadyPaired
		}
	}

	if _, err := tx.ExecContext(ctx, `INSERT INTO pairs (id) VALUES (?)`, pairID); err != nil {
		return err
	}
	if _, err := tx.ExecContext(ctx,
		`INSERT INTO pair_members (pair_id, user_id) VALUES (?, ?), (?, ?)`,
		pairID, creatorUserID, pairID, redeemerUserID); err != nil {
		return err
	}
	if _, err := tx.ExecContext(ctx,
		`UPDATE link_codes SET used_at = ? WHERE code_hash = ?`, time.Now(), codeHash); err != nil {
		return err
	}

	return tx.Commit()
}

// CreateLinkCode inserts a new, unused link code for userID.
func (s *PairingStore) CreateLinkCode(ctx context.Context, codeHash, userID string, expiresAt time.Time) error {
	_, err := s.db.ExecContext(ctx,
		`INSERT INTO link_codes (code_hash, user_id, expires_at) VALUES (?, ?, ?)`,
		codeHash, userID, expiresAt)
	return err
}

// Unlink marks userID's active pair as unlinked (F4), only if userID is
// actually a member of it. The pair row and its membership rows are kept,
// so both former partners can still read the pair's data until retention
// ends (spec Decisions #32, #36); either may join a new pair right away
// (spec Decision #46).
func (s *PairingStore) Unlink(ctx context.Context, userID string) error {
	result, err := s.db.ExecContext(ctx, `
		UPDATE pairs p
		JOIN pair_members pm ON pm.pair_id = p.id
		SET p.unlinked_at = NOW()
		WHERE pm.user_id = ? AND p.unlinked_at IS NULL`,
		userID)
	if err != nil {
		return err
	}
	rows, err := result.RowsAffected()
	if err != nil {
		return err
	}
	if rows == 0 {
		return ErrNotFound
	}
	return nil
}
