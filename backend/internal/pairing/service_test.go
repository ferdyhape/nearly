package pairing

import (
	"context"
	"os"
	"testing"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/storage"
)

// newTestService opens the database named by TEST_DATABASE_URL, migrates
// it, and returns a Service plus a cleanup that truncates every table so
// tests do not see each other's data. Skips when TEST_DATABASE_URL is
// unset, so `go test ./...` still passes without a database configured.
func newTestService(t *testing.T) *Service {
	t.Helper()
	dsn := os.Getenv("TEST_DATABASE_URL")
	if dsn == "" {
		t.Skip("TEST_DATABASE_URL not set; skipping tests that need a database")
	}

	db, err := storage.Open(context.Background(), dsn)
	if err != nil {
		t.Fatalf("open test database: %v", err)
	}
	t.Cleanup(func() { _ = db.Close() })

	if err := storage.Migrate(db); err != nil {
		t.Fatalf("migrate test database: %v", err)
	}

	for _, table := range []string{"inbox", "places", "location_points", "link_codes", "devices", "pair_members", "users", "pairs"} {
		if _, err := db.Exec("DELETE FROM " + table); err != nil {
			t.Fatalf("clean table %s: %v", table, err)
		}
	}

	return NewService(storage.NewPairingStore(db))
}

func TestCreateAccountAndAuthenticate(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	account, err := svc.CreateAccount(ctx)
	if err != nil {
		t.Fatalf("CreateAccount: %v", err)
	}
	if account.DeviceToken == "" || account.RecoveryKey == "" {
		t.Fatal("expected a non-empty device token and recovery key")
	}

	userID, err := svc.Authenticate(ctx, account.DeviceToken)
	if err != nil {
		t.Fatalf("Authenticate: %v", err)
	}
	if userID == "" {
		t.Fatal("expected a user id")
	}

	if _, err := svc.Authenticate(ctx, "not-a-real-token"); err != ErrUnauthorized {
		t.Fatalf("Authenticate with bad token: got %v, want ErrUnauthorized", err)
	}
}

func TestLinkTwoAccountsIntoAPair(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	a, err := svc.CreateAccount(ctx)
	if err != nil {
		t.Fatalf("CreateAccount a: %v", err)
	}
	b, err := svc.CreateAccount(ctx)
	if err != nil {
		t.Fatalf("CreateAccount b: %v", err)
	}
	userA, _ := svc.Authenticate(ctx, a.DeviceToken)
	userB, _ := svc.Authenticate(ctx, b.DeviceToken)

	code, expiresAt, err := svc.CreateLinkCode(ctx, userA)
	if err != nil {
		t.Fatalf("CreateLinkCode: %v", err)
	}
	if len(code) != 6 {
		t.Fatalf("code = %q, want 6 characters", code)
	}
	if !expiresAt.After(time.Now()) {
		t.Fatal("expected the code to expire in the future")
	}

	if err := svc.RedeemLinkCode(ctx, code, userB); err != nil {
		t.Fatalf("RedeemLinkCode: %v", err)
	}

	pairA, err := svc.Pair(ctx, userA)
	if err != nil {
		t.Fatalf("Pair(userA): %v", err)
	}
	pairB, err := svc.Pair(ctx, userB)
	if err != nil {
		t.Fatalf("Pair(userB): %v", err)
	}
	if pairA != pairB {
		t.Fatalf("pairA = %q, pairB = %q, want them equal", pairA, pairB)
	}
}

func TestRedeemLinkCodeRejectsReuse(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	a, _ := svc.CreateAccount(ctx)
	b, _ := svc.CreateAccount(ctx)
	c, _ := svc.CreateAccount(ctx)
	userA, _ := svc.Authenticate(ctx, a.DeviceToken)
	userB, _ := svc.Authenticate(ctx, b.DeviceToken)
	userC, _ := svc.Authenticate(ctx, c.DeviceToken)

	code, _, err := svc.CreateLinkCode(ctx, userA)
	if err != nil {
		t.Fatalf("CreateLinkCode: %v", err)
	}

	if err := svc.RedeemLinkCode(ctx, code, userB); err != nil {
		t.Fatalf("first redeem: %v", err)
	}
	if err := svc.RedeemLinkCode(ctx, code, userC); err != ErrCodeUsed {
		t.Fatalf("second redeem: got %v, want ErrCodeUsed", err)
	}
}

func TestRedeemLinkCodeRejectsSelf(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	a, _ := svc.CreateAccount(ctx)
	userA, _ := svc.Authenticate(ctx, a.DeviceToken)

	code, _, err := svc.CreateLinkCode(ctx, userA)
	if err != nil {
		t.Fatalf("CreateLinkCode: %v", err)
	}
	if err := svc.RedeemLinkCode(ctx, code, userA); err != ErrSelfPair {
		t.Fatalf("got %v, want ErrSelfPair", err)
	}
}

func TestRedeemLinkCodeRejectsAlreadyPaired(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	a, _ := svc.CreateAccount(ctx)
	b, _ := svc.CreateAccount(ctx)
	c, _ := svc.CreateAccount(ctx)
	userA, _ := svc.Authenticate(ctx, a.DeviceToken)
	userB, _ := svc.Authenticate(ctx, b.DeviceToken)
	userC, _ := svc.Authenticate(ctx, c.DeviceToken)

	code1, _, _ := svc.CreateLinkCode(ctx, userA)
	if err := svc.RedeemLinkCode(ctx, code1, userB); err != nil {
		t.Fatalf("redeem a+b: %v", err)
	}

	code2, _, _ := svc.CreateLinkCode(ctx, userA)
	if err := svc.RedeemLinkCode(ctx, code2, userC); err != ErrAlreadyPaired {
		t.Fatalf("got %v, want ErrAlreadyPaired", err)
	}
}

func TestRedeemLinkCodeRejectsUnknownCode(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	a, _ := svc.CreateAccount(ctx)
	userA, _ := svc.Authenticate(ctx, a.DeviceToken)

	if err := svc.RedeemLinkCode(ctx, "ZZZZZZ", userA); err != ErrInvalidCode {
		t.Fatalf("got %v, want ErrInvalidCode", err)
	}
}

func TestPairNotPairedYet(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	a, _ := svc.CreateAccount(ctx)
	userA, _ := svc.Authenticate(ctx, a.DeviceToken)

	if _, err := svc.Pair(ctx, userA); err != ErrNotPaired {
		t.Fatalf("got %v, want ErrNotPaired", err)
	}
}

func TestUnlinkThenRePairWithSomeoneNew(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	a, _ := svc.CreateAccount(ctx)
	b, _ := svc.CreateAccount(ctx)
	c, _ := svc.CreateAccount(ctx)
	userA, _ := svc.Authenticate(ctx, a.DeviceToken)
	userB, _ := svc.Authenticate(ctx, b.DeviceToken)
	userC, _ := svc.Authenticate(ctx, c.DeviceToken)

	code1, _, _ := svc.CreateLinkCode(ctx, userA)
	if err := svc.RedeemLinkCode(ctx, code1, userB); err != nil {
		t.Fatalf("redeem a+b: %v", err)
	}
	oldPair, err := svc.Pair(ctx, userA)
	if err != nil {
		t.Fatalf("Pair(userA) before unlink: %v", err)
	}

	if err := svc.Unlink(ctx, userA); err != nil {
		t.Fatalf("Unlink(userA): %v", err)
	}

	// Both former partners see "not paired" (an active pair), but neither
	// loses the ability to be the one who initiates a new pairing.
	if _, err := svc.Pair(ctx, userA); err != ErrNotPaired {
		t.Fatalf("Pair(userA) after unlink: got %v, want ErrNotPaired", err)
	}
	if _, err := svc.Pair(ctx, userB); err != ErrNotPaired {
		t.Fatalf("Pair(userB) after unlink: got %v, want ErrNotPaired", err)
	}

	// Spec Decision #46: either former partner can link with someone new
	// right away.
	code2, _, err := svc.CreateLinkCode(ctx, userA)
	if err != nil {
		t.Fatalf("CreateLinkCode after unlink: %v", err)
	}
	if err := svc.RedeemLinkCode(ctx, code2, userC); err != nil {
		t.Fatalf("RedeemLinkCode after unlink: %v", err)
	}
	newPair, err := svc.Pair(ctx, userA)
	if err != nil {
		t.Fatalf("Pair(userA) after re-pairing: %v", err)
	}
	if newPair == oldPair {
		t.Fatal("expected a new pair id, got the old (unlinked) one")
	}
}

func TestUnlinkWhenNotPaired(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	a, _ := svc.CreateAccount(ctx)
	userA, _ := svc.Authenticate(ctx, a.DeviceToken)

	if err := svc.Unlink(ctx, userA); err != ErrNotPaired {
		t.Fatalf("got %v, want ErrNotPaired", err)
	}
}

func TestRecoverDevice(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	account, err := svc.CreateAccount(ctx)
	if err != nil {
		t.Fatalf("CreateAccount: %v", err)
	}

	recovered, err := svc.RecoverDevice(ctx, account.RecoveryKey)
	if err != nil {
		t.Fatalf("RecoverDevice: %v", err)
	}
	if recovered.DeviceToken == "" || recovered.DeviceToken == account.DeviceToken {
		t.Fatalf("expected a new, distinct device token, got %q", recovered.DeviceToken)
	}

	userID, err := svc.Authenticate(ctx, recovered.DeviceToken)
	if err != nil {
		t.Fatalf("Authenticate with recovered token: %v", err)
	}

	originalUserID, err := svc.Authenticate(ctx, account.DeviceToken)
	if err != nil {
		t.Fatalf("Authenticate with original token: %v", err)
	}
	if userID != originalUserID {
		t.Fatalf("recovered device belongs to %q, want %q", userID, originalUserID)
	}
}

func TestRecoverDeviceRejectsUnknownKey(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	if _, err := svc.RecoverDevice(ctx, "not-a-real-recovery-key"); err != ErrUnauthorized {
		t.Fatalf("got %v, want ErrUnauthorized", err)
	}
}
