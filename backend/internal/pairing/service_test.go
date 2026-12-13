package pairing

import (
	"context"
	"os"
	"testing"
	"time"

	"github.com/google/uuid"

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

	for _, table := range []string{"inbox", "places", "location_points", "link_codes", "devices", "pair_members", "users", "pairs", "email_codes"} {
		if _, err := db.Exec("DELETE FROM " + table); err != nil {
			t.Fatalf("clean table %s: %v", table, err)
		}
	}

	return NewService(storage.NewPairingStore(db))
}

// testAccount is a throwaway account made straight in the store.
type testAccount struct{ DeviceToken string }

// CreateAccount makes a user and its first device for tests.
func (s *Service) CreateAccount(ctx context.Context) (testAccount, error) {
	userID := uuid.NewString()
	if err := s.store.CreateIdentityUser(ctx, userID, userID+"@test.local", "", ""); err != nil {
		return testAccount{}, err
	}
	token, err := s.IssueDevice(ctx, userID)
	return testAccount{DeviceToken: token}, err
}

func TestCreateAccountAndAuthenticate(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	account, err := svc.CreateAccount(ctx)
	if err != nil {
		t.Fatalf("CreateAccount: %v", err)
	}
	if account.DeviceToken == "" {
		t.Fatal("expected a non-empty device token")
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

func TestIssueDeviceAddsSecondDevice(t *testing.T) {
	svc := newTestService(t)
	ctx := context.Background()

	account, err := svc.CreateAccount(ctx)
	if err != nil {
		t.Fatalf("CreateAccount: %v", err)
	}
	userID, _ := svc.Authenticate(ctx, account.DeviceToken)

	second, err := svc.IssueDevice(ctx, userID)
	if err != nil {
		t.Fatalf("IssueDevice: %v", err)
	}
	if second == account.DeviceToken {
		t.Fatal("expected a distinct device token")
	}
	if got, err := svc.Authenticate(ctx, second); err != nil || got != userID {
		t.Fatalf("second device: user %q err %v, want %q", got, err, userID)
	}

	if err := svc.SignOut(ctx, second); err != nil {
		t.Fatalf("SignOut: %v", err)
	}
	if _, err := svc.Authenticate(ctx, second); err != ErrUnauthorized {
		t.Fatalf("after sign out: got %v, want ErrUnauthorized", err)
	}
	if _, err := svc.Authenticate(ctx, account.DeviceToken); err != nil {
		t.Fatalf("the other phone must stay signed in: %v", err)
	}
}
