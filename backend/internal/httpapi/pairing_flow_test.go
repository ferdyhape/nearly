package httpapi

import (
	"bytes"
	"context"
	"database/sql"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"os"
	"strings"
	"testing"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/location"
	"github.com/ferdyhape/nearly/backend/internal/pairing"
	"github.com/ferdyhape/nearly/backend/internal/profile"
	"github.com/ferdyhape/nearly/backend/internal/storage"
)

// flowEnv drives the real HTTP handlers against a real database, the same
// calls the Android app makes. It needs TEST_DATABASE_URL and wipes every
// table, so it refuses any database whose name does not end in "_test".
type flowEnv struct {
	t      *testing.T
	server *httptest.Server
	db     *sql.DB
}

type account struct {
	token       string
	recoveryKey string
}

func newFlowEnv(t *testing.T) *flowEnv {
	t.Helper()
	dsn := os.Getenv("TEST_DATABASE_URL")
	if dsn == "" {
		t.Skip("TEST_DATABASE_URL not set; skipping HTTP flow tests")
	}
	name := dsn[strings.LastIndex(dsn, "/")+1:]
	if i := strings.Index(name, "?"); i >= 0 {
		name = name[:i]
	}
	if !strings.HasSuffix(name, "_test") {
		t.Fatalf("refusing to wipe database %q: name must end in _test", name)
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

	pairs := storage.NewPairingStore(db)
	locations := location.NewService(pairs, storage.NewLocationStore(db), storage.NewControlsStore(db), nil)
	photos, err := storage.NewPhotoStore(t.TempDir())
	if err != nil {
		t.Fatalf("photo store: %v", err)
	}
	profiles := profile.NewService(storage.NewProfileStore(db), photos)
	server := httptest.NewServer(NewHandler(pairing.NewService(pairs), locations, profiles))
	t.Cleanup(server.Close)
	return &flowEnv{t: t, server: server, db: db}
}

// call sends a request and returns the status code and decoded JSON body.
func (e *flowEnv) call(method, path, token string, body any) (int, map[string]any) {
	e.t.Helper()
	var reader *bytes.Reader
	if body != nil {
		raw, err := json.Marshal(body)
		if err != nil {
			e.t.Fatalf("marshal body: %v", err)
		}
		reader = bytes.NewReader(raw)
	} else {
		reader = bytes.NewReader(nil)
	}
	req, err := http.NewRequest(method, e.server.URL+path, reader)
	if err != nil {
		e.t.Fatalf("new request: %v", err)
	}
	if token != "" {
		req.Header.Set("Authorization", "Bearer "+token)
	}
	res, err := http.DefaultClient.Do(req)
	if err != nil {
		e.t.Fatalf("%s %s: %v", method, path, err)
	}
	defer func() { _ = res.Body.Close() }()
	out := map[string]any{}
	_ = json.NewDecoder(res.Body).Decode(&out)
	return res.StatusCode, out
}

func (e *flowEnv) newAccount() account {
	e.t.Helper()
	status, body := e.call(http.MethodPost, "/accounts", "", nil)
	if status != http.StatusCreated {
		e.t.Fatalf("create account: status %d", status)
	}
	return account{token: body["device_token"].(string), recoveryKey: body["recovery_key"].(string)}
}

func (e *flowEnv) newCode(a account) string {
	e.t.Helper()
	status, body := e.call(http.MethodPost, "/pairs/links", a.token, nil)
	if status != http.StatusCreated {
		e.t.Fatalf("create link code: status %d", status)
	}
	return body["code"].(string)
}

func (e *flowEnv) redeem(a account, code string) int {
	e.t.Helper()
	status, _ := e.call(http.MethodPost, "/pairs/links/redeem", a.token, map[string]string{"code": code})
	return status
}

func (e *flowEnv) pairStatus(a account) int {
	e.t.Helper()
	status, _ := e.call(http.MethodGet, "/pairs/me", a.token, nil)
	return status
}

func (e *flowEnv) pairTwo() (account, account) {
	e.t.Helper()
	a, b := e.newAccount(), e.newAccount()
	if status := e.redeem(b, e.newCode(a)); status != http.StatusNoContent {
		e.t.Fatalf("redeem: status %d, want 204", status)
	}
	return a, b
}

func TestFlowLinkAndUnlink(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.newAccount(), e.newAccount()

	if got := e.pairStatus(a); got != http.StatusNotFound {
		t.Fatalf("A before link: %d, want 404", got)
	}
	code := e.newCode(a)
	if len(code) != 6 {
		t.Fatalf("code %q: want 6 characters", code)
	}
	if got := e.redeem(b, code); got != http.StatusNoContent {
		t.Fatalf("redeem: %d, want 204", got)
	}
	if e.pairStatus(a) != http.StatusOK || e.pairStatus(b) != http.StatusOK {
		t.Fatal("both partners should see the pair")
	}

	if status, _ := e.call(http.MethodDelete, "/pairs/me", a.token, nil); status != http.StatusNoContent {
		t.Fatalf("unlink: %d, want 204", status)
	}
	// The partner's next poll sees the unlink (Decision #48).
	if got := e.pairStatus(b); got != http.StatusNotFound {
		t.Fatalf("B after A unlinked: %d, want 404", got)
	}
	if status, _ := e.call(http.MethodDelete, "/pairs/me", a.token, nil); status != http.StatusNotFound {
		t.Fatalf("unlink when not paired: %d, want 404", status)
	}
}

func TestFlowBadCodes(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.newAccount(), e.newAccount()

	if got := e.redeem(b, "ZZZZZZ"); got != http.StatusBadRequest {
		t.Fatalf("unknown code: %d, want 400", got)
	}
	if status, _ := e.call(http.MethodPost, "/pairs/links/redeem", b.token, map[string]string{"code": ""}); status != http.StatusBadRequest {
		t.Fatalf("empty code: %d, want 400", status)
	}
	if got := e.redeem(a, e.newCode(a)); got != http.StatusBadRequest {
		t.Fatalf("own code: %d, want 400", got)
	}
}

func TestFlowExpiredCode(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.newAccount(), e.newAccount()
	code := e.newCode(a)

	if _, err := e.db.Exec("UPDATE link_codes SET expires_at = ?", time.Now().Add(-time.Minute)); err != nil {
		t.Fatalf("expire code: %v", err)
	}
	if got := e.redeem(b, code); got != http.StatusBadRequest {
		t.Fatalf("expired code: %d, want 400", got)
	}
	if e.pairStatus(a) != http.StatusNotFound || e.pairStatus(b) != http.StatusNotFound {
		t.Fatal("an expired code must not create a pair")
	}
}

func TestFlowUsedCodeAndThirdAccount(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.newAccount(), e.newAccount()
	code := e.newCode(a)
	if got := e.redeem(b, code); got != http.StatusNoContent {
		t.Fatalf("first redeem: %d, want 204", got)
	}

	c := e.newAccount()
	if got := e.redeem(c, code); got != http.StatusBadRequest {
		t.Fatalf("third account on used code: %d, want 400", got)
	}
	if got := e.pairStatus(c); got != http.StatusNotFound {
		t.Fatalf("C must stay unpaired: %d, want 404", got)
	}

	time.Sleep(2 * time.Second) // let the per-IP guess limiter refill
	// C gets a fresh code, but A is already paired and cannot be pulled in.
	if got := e.redeem(a, e.newCode(c)); got != http.StatusConflict {
		t.Fatalf("paired A redeeming C's code: %d, want 409", got)
	}
	if got := e.redeem(c, e.newCode(a)); got != http.StatusConflict {
		t.Fatalf("C redeeming paired A's new code: %d, want 409", got)
	}
}

func TestFlowRecovery(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()

	status, body := e.call(http.MethodPost, "/devices/recovery", "", map[string]string{"recovery_key": a.recoveryKey})
	if status != http.StatusCreated {
		t.Fatalf("recover: %d, want 201", status)
	}
	newDevice := account{token: body["device_token"].(string)}
	if e.pairStatus(newDevice) != http.StatusOK {
		t.Fatal("the recovered device should still be paired with B")
	}
	if e.pairStatus(b) != http.StatusOK {
		t.Fatal("B should stay paired")
	}

	if status, _ := e.call(http.MethodPost, "/devices/recovery", "", map[string]string{"recovery_key": "WRONGKEY"}); status != http.StatusUnauthorized {
		t.Fatalf("wrong key: %d, want 401", status)
	}
}

func TestFlowIsolationAndAuth(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()
	outsider := e.newAccount()

	var pairA, pairB, pairOutsider string
	for _, x := range []struct {
		who account
		dst *string
	}{{a, &pairA}, {b, &pairB}, {outsider, &pairOutsider}} {
		status, body := e.call(http.MethodGet, "/pairs/me", x.who.token, nil)
		if status == http.StatusOK {
			*x.dst = body["pair_id"].(string)
		}
	}
	if pairA == "" || pairA != pairB {
		t.Fatalf("A and B must share one pair, got %q and %q", pairA, pairB)
	}
	if pairOutsider != "" {
		t.Fatal("an outsider must not see any pair")
	}

	if status, _ := e.call(http.MethodGet, "/pairs/me", "", nil); status != http.StatusUnauthorized {
		t.Fatalf("no token: %d, want 401", status)
	}
	if status, _ := e.call(http.MethodGet, "/pairs/me", "not-a-token", nil); status != http.StatusUnauthorized {
		t.Fatalf("bad token: %d, want 401", status)
	}
}
