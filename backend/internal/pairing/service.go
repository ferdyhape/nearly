// Package pairing implements the Pairing & Account module (PRD 01): an
// account per partner, linking two accounts into a pair by a short-lived
// code, and authenticating a device for every other request.
package pairing

import (
	"context"
	"crypto/rand"
	"crypto/sha256"
	"encoding/base32"
	"encoding/hex"
	"errors"
	"fmt"
	"time"

	"github.com/google/uuid"

	"github.com/ferdyhape/nearly/backend/internal/storage"
)

// LinkCodeTTL is how long a link code stays valid (spec Decision #37).
const LinkCodeTTL = 10 * time.Minute

// Errors a handler maps to an HTTP status; they do not leak storage details.
var (
	ErrUnauthorized  = errors.New("pairing: invalid or unknown device token")
	ErrInvalidCode   = errors.New("pairing: link code not found")
	ErrCodeUsed      = errors.New("pairing: link code already used")
	ErrCodeExpired   = errors.New("pairing: link code expired")
	ErrAlreadyPaired = errors.New("pairing: user already paired")
	ErrSelfPair      = errors.New("pairing: cannot redeem your own link code")
	ErrNotPaired     = errors.New("pairing: user is not paired")
)

// linkCodeAlphabet excludes characters easily confused when read aloud or
// typed (I, L, O, U), matching Crockford's base32.
const linkCodeAlphabet = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

// Service holds the Pairing & Account business rules, on top of PairingStore.
type Service struct {
	store *storage.PairingStore
}

// NewService builds a Service over store.
func NewService(store *storage.PairingStore) *Service {
	return &Service{store: store}
}

// NewAccount is what CreateAccount returns: the recovery key is shown to the
// user once and is never retrievable again.
type NewAccount struct {
	DeviceToken string
	RecoveryKey string
}

// CreateAccount creates a new, unpaired user with its first device (F1).
func (s *Service) CreateAccount(ctx context.Context) (NewAccount, error) {
	userID := uuid.NewString()
	recoveryKey, recoveryKeyHash, err := newSecret(20)
	if err != nil {
		return NewAccount{}, fmt.Errorf("generate recovery key: %w", err)
	}
	if err := s.store.CreateUser(ctx, userID, recoveryKeyHash); err != nil {
		return NewAccount{}, fmt.Errorf("create user: %w", err)
	}

	deviceID := uuid.NewString()
	deviceToken, deviceTokenHash, err := newSecret(32)
	if err != nil {
		return NewAccount{}, fmt.Errorf("generate device token: %w", err)
	}
	if err := s.store.CreateDevice(ctx, deviceID, userID, deviceTokenHash); err != nil {
		return NewAccount{}, fmt.Errorf("create device: %w", err)
	}

	return NewAccount{DeviceToken: deviceToken, RecoveryKey: recoveryKey}, nil
}

// Authenticate resolves a device token from an incoming request to the user
// id it belongs to.
func (s *Service) Authenticate(ctx context.Context, deviceToken string) (string, error) {
	userID, err := s.store.UserIDByDeviceTokenHash(ctx, hashToken(deviceToken))
	if errors.Is(err, storage.ErrNotFound) {
		return "", ErrUnauthorized
	}
	if err != nil {
		return "", fmt.Errorf("authenticate device: %w", err)
	}
	return userID, nil
}

// CreateLinkCode creates a link code for userID to share with their partner
// (F2). The code is valid for LinkCodeTTL and single use.
func (s *Service) CreateLinkCode(ctx context.Context, userID string) (code string, expiresAt time.Time, err error) {
	code, err = randomCode(6)
	if err != nil {
		return "", time.Time{}, fmt.Errorf("generate link code: %w", err)
	}
	expiresAt = time.Now().Add(LinkCodeTTL)
	if err := s.store.CreateLinkCode(ctx, hashToken(code), userID, expiresAt); err != nil {
		return "", time.Time{}, fmt.Errorf("create link code: %w", err)
	}
	return code, expiresAt, nil
}

// RedeemLinkCode links redeemerUserID with the link code's creator into a
// new pair (F2). Only the two paired users can then see the pair's data
// (F3): callers always resolve the acting user through Authenticate first,
// never a pair by ID supplied by the request.
func (s *Service) RedeemLinkCode(ctx context.Context, code, redeemerUserID string) error {
	pairID := uuid.NewString()
	err := s.store.RedeemLinkCode(ctx, hashToken(code), redeemerUserID, pairID)
	switch {
	case errors.Is(err, storage.ErrNotFound):
		return ErrInvalidCode
	case errors.Is(err, storage.ErrLinkCodeUsed):
		return ErrCodeUsed
	case errors.Is(err, storage.ErrLinkCodeExpired):
		return ErrCodeExpired
	case errors.Is(err, storage.ErrAlreadyPaired):
		return ErrAlreadyPaired
	case errors.Is(err, storage.ErrSelfPair):
		return ErrSelfPair
	case err != nil:
		return fmt.Errorf("redeem link code: %w", err)
	}
	return nil
}

// Pair returns userID's current, active pair id (F3: used only to answer
// "what is my own pair", never to look up an arbitrary pair). It returns
// ErrNotPaired once the pair has been unlinked, even though both former
// partners keep access to that pair's historical data elsewhere.
func (s *Service) Pair(ctx context.Context, userID string) (string, error) {
	pair, err := s.store.ActivePairForUser(ctx, userID)
	if errors.Is(err, storage.ErrNotFound) {
		return "", ErrNotPaired
	}
	if err != nil {
		return "", fmt.Errorf("get pair: %w", err)
	}
	return pair.ID, nil
}

// Unlink ends userID's active pair (F4). The pair and its membership are
// kept, not deleted, so both former partners can still read its data until
// retention ends (spec Decisions #32, #36); either may link with someone
// new right away (spec Decision #46).
func (s *Service) Unlink(ctx context.Context, userID string) error {
	err := s.store.Unlink(ctx, userID)
	if errors.Is(err, storage.ErrNotFound) {
		return ErrNotPaired
	}
	if err != nil {
		return fmt.Errorf("unlink: %w", err)
	}
	return nil
}

// RecoveredDevice is what RecoverDevice returns: a new device token for the
// account the recovery key belongs to.
type RecoveredDevice struct {
	DeviceToken string
}

// RecoverDevice issues a new device for the account identified by
// recoveryKey (F5: move to a new phone). The recovery key itself is not
// rotated: it is a high-entropy backup secret meant to be used more than
// once if the owner replaces their phone again later.
func (s *Service) RecoverDevice(ctx context.Context, recoveryKey string) (RecoveredDevice, error) {
	userID, err := s.store.UserIDByRecoveryKeyHash(ctx, hashToken(recoveryKey))
	if errors.Is(err, storage.ErrNotFound) {
		return RecoveredDevice{}, ErrUnauthorized
	}
	if err != nil {
		return RecoveredDevice{}, fmt.Errorf("look up recovery key: %w", err)
	}

	deviceID := uuid.NewString()
	deviceToken, deviceTokenHash, err := newSecret(32)
	if err != nil {
		return RecoveredDevice{}, fmt.Errorf("generate device token: %w", err)
	}
	if err := s.store.CreateDevice(ctx, deviceID, userID, deviceTokenHash); err != nil {
		return RecoveredDevice{}, fmt.Errorf("create device: %w", err)
	}

	return RecoveredDevice{DeviceToken: deviceToken}, nil
}

// newSecret returns a random secret of n bytes, base32-encoded for display,
// plus the hex-encoded SHA-256 hash stored in its place. The secret is high
// entropy and random (never a user-chosen password), so a fast, deterministic
// hash is appropriate here, unlike a password hash.
func newSecret(n int) (secret, hash string, err error) {
	buf := make([]byte, n)
	if _, err := rand.Read(buf); err != nil {
		return "", "", err
	}
	secret = base32.StdEncoding.WithPadding(base32.NoPadding).EncodeToString(buf)
	return secret, hashToken(secret), nil
}

func hashToken(token string) string {
	sum := sha256.Sum256([]byte(token))
	return hex.EncodeToString(sum[:])
}

// randomCode returns a random, human-typeable code of n characters.
func randomCode(n int) (string, error) {
	buf := make([]byte, n)
	if _, err := rand.Read(buf); err != nil {
		return "", err
	}
	code := make([]byte, n)
	for i, b := range buf {
		code[i] = linkCodeAlphabet[int(b)%len(linkCodeAlphabet)]
	}
	return string(code), nil
}
