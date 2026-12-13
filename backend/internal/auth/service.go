// Package auth implements sign-up and sign-in with Google or with email and
// password confirmed by a 6-digit emailed code (spec Decision #62).
package auth

import (
	"context"
	"crypto/rand"
	"crypto/sha256"
	"crypto/subtle"
	"encoding/hex"
	"errors"
	"fmt"
	"math/big"
	"net/mail"
	"strings"
	"time"

	"github.com/google/uuid"
	"golang.org/x/crypto/bcrypt"

	"github.com/ferdyhape/nearly/backend/internal/pairing"
	"github.com/ferdyhape/nearly/backend/internal/storage"
)

const (
	// CodeTTL is how long an emailed code stays valid.
	CodeTTL = 10 * time.Minute
	// MaxAttempts is how many wrong codes are accepted before the code dies.
	MaxAttempts = 5
	// ResendAfter is the shortest gap between two codes to the same email.
	ResendAfter = 60 * time.Second
	// MinPasswordLength and maxPasswordBytes (bcrypt's limit) bound passwords.
	MinPasswordLength = 8
	maxPasswordBytes  = 72

	purposeSignup = "signup"
	purposeReset  = "reset"
)

// Errors a handler maps to an HTTP status.
var (
	ErrInvalidEmail      = errors.New("auth: invalid email")
	ErrWeakPassword      = errors.New("auth: password too short or too long")
	ErrEmailTaken        = errors.New("auth: email already has an account")
	ErrBadCredentials    = errors.New("auth: wrong email or password")
	ErrBadCode           = errors.New("auth: code is wrong, expired or used")
	ErrTooSoon           = errors.New("auth: wait before asking for another code")
	ErrNotConfigured     = errors.New("auth: this sign-in method is not configured")
	ErrGoogleToken       = errors.New("auth: google sign-in was refused")
	ErrGoogleNeedsMethod = errors.New("auth: google email is not verified")
)

// Mailer sends one plain-text email.
type Mailer interface {
	Send(ctx context.Context, to, subject, body string) error
}

// GoogleClaims is what a verified Google ID token tells us.
type GoogleClaims struct {
	Sub           string
	Email         string
	EmailVerified bool
}

// GoogleVerifier checks a Google ID token.
type GoogleVerifier interface {
	Verify(ctx context.Context, idToken string) (GoogleClaims, error)
}

// Service holds the sign-in rules.
type Service struct {
	store   *storage.PairingStore
	devices *pairing.Service
	mailer  Mailer
	google  GoogleVerifier
	now     func() time.Time
}

// NewService builds a Service. mailer or google may be nil: the matching
// sign-in method then answers ErrNotConfigured.
func NewService(store *storage.PairingStore, devices *pairing.Service, mailer Mailer, google GoogleVerifier) *Service {
	return &Service{store: store, devices: devices, mailer: mailer, google: google, now: time.Now}
}

// Me is what the app may know about its own account.
type Me struct {
	Email       string
	HasPassword bool
	HasGoogle   bool
}

// Register starts email sign-up: it checks the email is free and mails a code.
func (s *Service) Register(ctx context.Context, email, password string) error {
	if s.mailer == nil {
		return ErrNotConfigured
	}
	email, err := normalizeEmail(email)
	if err != nil {
		return err
	}
	if len(password) < MinPasswordLength || len(password) > maxPasswordBytes {
		return ErrWeakPassword
	}
	if _, err := s.store.UserByEmail(ctx, email); err == nil {
		return ErrEmailTaken
	} else if !errors.Is(err, storage.ErrNotFound) {
		return fmt.Errorf("look up email: %w", err)
	}
	hash, err := bcrypt.GenerateFromPassword([]byte(password), bcrypt.DefaultCost)
	if err != nil {
		return fmt.Errorf("hash password: %w", err)
	}
	return s.sendCode(ctx, email, purposeSignup, string(hash), "Your Nearly sign-up code")
}

// VerifyRegister confirms the code, creates the account and signs the phone in.
func (s *Service) VerifyRegister(ctx context.Context, email, code string) (string, error) {
	email, err := normalizeEmail(email)
	if err != nil {
		return "", err
	}
	pending, err := s.checkCode(ctx, email, purposeSignup, code)
	if err != nil {
		return "", err
	}
	userID := uuid.NewString()
	err = s.store.CreateIdentityUser(ctx, userID, email, pending.PasswordHash, "")
	if errors.Is(err, storage.ErrEmailTaken) {
		return "", ErrEmailTaken
	}
	if err != nil {
		return "", fmt.Errorf("create user: %w", err)
	}
	_ = s.store.DeleteEmailCode(ctx, email, purposeSignup)
	return s.devices.IssueDevice(ctx, userID)
}

// dummyHash makes a login for an unknown email cost the same as a real one.
var dummyHash, _ = bcrypt.GenerateFromPassword([]byte("nearly-dummy-password"), bcrypt.DefaultCost)

// Login signs in with email and password.
func (s *Service) Login(ctx context.Context, email, password string) (string, error) {
	email, err := normalizeEmail(email)
	if err != nil {
		return "", ErrBadCredentials
	}
	user, err := s.store.UserByEmail(ctx, email)
	if errors.Is(err, storage.ErrNotFound) || (err == nil && user.PasswordHash == "") {
		_ = bcrypt.CompareHashAndPassword(dummyHash, []byte(password))
		return "", ErrBadCredentials
	}
	if err != nil {
		return "", fmt.Errorf("look up user: %w", err)
	}
	if bcrypt.CompareHashAndPassword([]byte(user.PasswordHash), []byte(password)) != nil {
		return "", ErrBadCredentials
	}
	return s.devices.IssueDevice(ctx, user.ID)
}

// Google signs in (or signs up) with a Google ID token.
func (s *Service) Google(ctx context.Context, idToken string) (string, error) {
	if s.google == nil {
		return "", ErrNotConfigured
	}
	claims, err := s.google.Verify(ctx, idToken)
	if err != nil {
		return "", fmt.Errorf("%w: %v", ErrGoogleToken, err)
	}
	if claims.Sub == "" || !claims.EmailVerified {
		return "", ErrGoogleNeedsMethod
	}
	email, err := normalizeEmail(claims.Email)
	if err != nil {
		return "", ErrGoogleToken
	}

	user, err := s.store.UserByGoogleSub(ctx, claims.Sub)
	if errors.Is(err, storage.ErrNotFound) {
		user, err = s.store.UserByEmail(ctx, email)
		switch {
		case err == nil:
			// Same verified email: attach Google to the existing account.
			if err := s.store.LinkGoogle(ctx, user.ID, claims.Sub, email); err != nil {
				return "", fmt.Errorf("link google: %w", err)
			}
		case errors.Is(err, storage.ErrNotFound):
			user = storage.User{ID: uuid.NewString()}
			if err := s.store.CreateIdentityUser(ctx, user.ID, email, "", claims.Sub); err != nil {
				return "", fmt.Errorf("create google user: %w", err)
			}
		default:
			return "", fmt.Errorf("look up email: %w", err)
		}
	} else if err != nil {
		return "", fmt.Errorf("look up google user: %w", err)
	}
	return s.devices.IssueDevice(ctx, user.ID)
}

// Forgot mails a reset code. It answers nil for unknown emails so it cannot
// be used to find out who has an account; only throttling is reported.
func (s *Service) Forgot(ctx context.Context, email string) error {
	if s.mailer == nil {
		return ErrNotConfigured
	}
	email, err := normalizeEmail(email)
	if err != nil {
		return err
	}
	if _, err := s.store.UserByEmail(ctx, email); errors.Is(err, storage.ErrNotFound) {
		return nil
	} else if err != nil {
		return fmt.Errorf("look up email: %w", err)
	}
	return s.sendCode(ctx, email, purposeReset, "", "Your Nearly password reset code")
}

// Reset sets a new password with the emailed code, signs every old phone
// out and signs this one in.
func (s *Service) Reset(ctx context.Context, email, code, newPassword string) (string, error) {
	email, err := normalizeEmail(email)
	if err != nil {
		return "", err
	}
	if len(newPassword) < MinPasswordLength || len(newPassword) > maxPasswordBytes {
		return "", ErrWeakPassword
	}
	if _, err := s.checkCode(ctx, email, purposeReset, code); err != nil {
		return "", err
	}
	user, err := s.store.UserByEmail(ctx, email)
	if err != nil {
		return "", ErrBadCode
	}
	hash, err := bcrypt.GenerateFromPassword([]byte(newPassword), bcrypt.DefaultCost)
	if err != nil {
		return "", fmt.Errorf("hash password: %w", err)
	}
	if err := s.store.SetPassword(ctx, user.ID, string(hash)); err != nil {
		return "", fmt.Errorf("set password: %w", err)
	}
	if err := s.store.DeleteDevices(ctx, user.ID); err != nil {
		return "", fmt.Errorf("sign out old phones: %w", err)
	}
	_ = s.store.DeleteEmailCode(ctx, email, purposeReset)
	return s.devices.IssueDevice(ctx, user.ID)
}

// Account returns the sign-in facts of userID.
func (s *Service) Account(ctx context.Context, userID string) (Me, error) {
	u, err := s.store.UserByID(ctx, userID)
	if err != nil {
		return Me{}, fmt.Errorf("look up account: %w", err)
	}
	return Me{Email: u.Email, HasPassword: u.PasswordHash != "", HasGoogle: u.GoogleSub != ""}, nil
}

func (s *Service) sendCode(ctx context.Context, email, purpose, passwordHash, subject string) error {
	if prev, err := s.store.EmailCodeFor(ctx, email, purpose); err == nil {
		if s.now().Before(prev.ExpiresAt.Add(-CodeTTL).Add(ResendAfter)) {
			return ErrTooSoon
		}
	}
	code, err := newCode()
	if err != nil {
		return fmt.Errorf("generate code: %w", err)
	}
	if err := s.store.PutEmailCode(ctx, email, purpose, hashCode(email, code), passwordHash, s.now().Add(CodeTTL)); err != nil {
		return fmt.Errorf("store code: %w", err)
	}
	body := fmt.Sprintf("Your Nearly code is %s.\n\nIt works for 10 minutes. If you did not ask for it, you can ignore this email.\n", code)
	if err := s.mailer.Send(ctx, email, subject, body); err != nil {
		return fmt.Errorf("send email: %w", err)
	}
	return nil
}

// checkCode verifies a code and counts wrong guesses; after MaxAttempts the
// code is gone.
func (s *Service) checkCode(ctx context.Context, email, purpose, code string) (storage.EmailCode, error) {
	pending, err := s.store.EmailCodeFor(ctx, email, purpose)
	if errors.Is(err, storage.ErrNotFound) {
		return storage.EmailCode{}, ErrBadCode
	}
	if err != nil {
		return storage.EmailCode{}, fmt.Errorf("look up code: %w", err)
	}
	if s.now().After(pending.ExpiresAt) || pending.Attempts >= MaxAttempts {
		_ = s.store.DeleteEmailCode(ctx, email, purpose)
		return storage.EmailCode{}, ErrBadCode
	}
	if subtle.ConstantTimeCompare([]byte(hashCode(email, strings.TrimSpace(code))), []byte(pending.CodeHash)) != 1 {
		_ = s.store.AddEmailCodeAttempt(ctx, email, purpose)
		return storage.EmailCode{}, ErrBadCode
	}
	return pending, nil
}

func normalizeEmail(raw string) (string, error) {
	raw = strings.ToLower(strings.TrimSpace(raw))
	if raw == "" || len(raw) > 254 || strings.ContainsAny(raw, "\r\n<>\" ") {
		return "", ErrInvalidEmail
	}
	addr, err := mail.ParseAddress(raw)
	if err != nil || addr.Address != raw || !strings.Contains(raw[strings.LastIndex(raw, "@"):], ".") {
		return "", ErrInvalidEmail
	}
	return raw, nil
}

func newCode() (string, error) {
	n, err := rand.Int(rand.Reader, big.NewInt(1_000_000))
	if err != nil {
		return "", err
	}
	return fmt.Sprintf("%06d", n.Int64()), nil
}

func hashCode(email, code string) string {
	sum := sha256.Sum256([]byte(email + "|" + code))
	return hex.EncodeToString(sum[:])
}
