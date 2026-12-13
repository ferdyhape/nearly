package httpapi

import (
	"bytes"
	"context"
	"database/sql"
	"encoding/json"
	"errors"
	"fmt"
	"net/http"
	"net/http/httptest"
	"os"
	"regexp"
	"strings"
	"sync"
	"testing"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/auth"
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
	mail   *fakeMailer
	seq    int
}

type account struct {
	token string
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
	for _, table := range []string{"inbox", "place_presence", "places", "location_points", "link_codes", "email_codes", "devices", "pair_members", "users", "pairs"} {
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
	pairSvc := pairing.NewService(pairs)
	mailer := &fakeMailer{}
	google := fakeGoogle{claims: map[string]auth.GoogleClaims{
		"google-ok": {Sub: "g-1", Email: "g@test.local", EmailVerified: true},
		"google-unverified": {Sub: "g-2", Email: "u@test.local", EmailVerified: false},
	}}
	authSvc := auth.NewService(pairs, pairSvc, mailer, google)
	server := httptest.NewServer(NewHandler(pairSvc, locations, profiles, WithLiveStream(), WithAuth(authSvc)))
	t.Cleanup(server.Close)
	return &flowEnv{t: t, server: server, db: db, mail: mailer}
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
	e.seq++
	email := fmt.Sprintf("user%d@test.local", e.seq)
	if status, _ := e.call(http.MethodPost, "/auth/register", "", map[string]string{"email": email, "password": "password-123"}); status != http.StatusNoContent {
		e.t.Fatalf("register: status %d", status)
	}
	status, body := e.call(http.MethodPost, "/auth/register/verify", "", map[string]string{"email": email, "code": e.mail.codeFor(email)})
	if status != http.StatusCreated {
		e.t.Fatalf("verify: status %d", status)
	}
	return account{token: body["device_token"].(string)}
}

// fakeMailer remembers the last code mailed to each address.
type fakeMailer struct {
	mu    sync.Mutex
	codes map[string]string
}

var codeInMail = regexp.MustCompile(`\d{6}`)

func (m *fakeMailer) Send(_ context.Context, to, _, body string) error {
	m.mu.Lock()
	defer m.mu.Unlock()
	if m.codes == nil {
		m.codes = map[string]string{}
	}
	m.codes[to] = codeInMail.FindString(body)
	return nil
}

func (m *fakeMailer) codeFor(email string) string {
	m.mu.Lock()
	defer m.mu.Unlock()
	return m.codes[email]
}

type fakeGoogle struct{ claims map[string]auth.GoogleClaims }

func (g fakeGoogle) Verify(_ context.Context, idToken string) (auth.GoogleClaims, error) {
	if c, ok := g.claims[idToken]; ok {
		return c, nil
	}
	return auth.GoogleClaims{}, errors.New("bad token")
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

func TestFlowEmailAccount(t *testing.T) {
	e := newFlowEnv(t)
	const email, pw = "me@test.local", "password-123"
	post := func(path string, body map[string]string) (int, map[string]any) {
		return e.call(http.MethodPost, path, "", body)
	}

	if s, _ := post("/auth/register", map[string]string{"email": "nope", "password": pw}); s != http.StatusBadRequest {
		t.Fatalf("bad email: %d, want 400", s)
	}
	if s, _ := post("/auth/register", map[string]string{"email": email, "password": "short"}); s != http.StatusBadRequest {
		t.Fatalf("short password: %d, want 400", s)
	}
	if s, _ := post("/auth/register", map[string]string{"email": email, "password": pw}); s != http.StatusNoContent {
		t.Fatalf("register: %d", s)
	}
	if s, _ := post("/auth/register", map[string]string{"email": email, "password": pw}); s != http.StatusTooManyRequests {
		t.Fatalf("second code right away: %d, want 429", s)
	}
	if s, _ := post("/auth/register/verify", map[string]string{"email": email, "code": "000000"}); s != http.StatusBadRequest {
		t.Fatalf("wrong code: %d, want 400", s)
	}
	s, body := post("/auth/register/verify", map[string]string{"email": email, "code": e.mail.codeFor(email)})
	if s != http.StatusCreated {
		t.Fatalf("verify: %d", s)
	}
	token := body["device_token"].(string)
	if s, _ := post("/auth/register/verify", map[string]string{"email": email, "code": e.mail.codeFor(email)}); s != http.StatusBadRequest {
		t.Fatalf("code reused: %d, want 400", s)
	}
	if s, _ := post("/auth/register", map[string]string{"email": email, "password": pw}); s != http.StatusConflict {
		t.Fatalf("email taken: %d, want 409", s)
	}

	if s, b := e.call(http.MethodGet, "/accounts/me", token, nil); s != http.StatusOK || b["email"] != email || b["has_password"] != true {
		t.Fatalf("me: %d %v", s, b)
	}

	if s, _ := post("/auth/login", map[string]string{"email": email, "password": "wrong-password"}); s != http.StatusUnauthorized {
		t.Fatalf("wrong password: %d, want 401", s)
	}
	s, body = post("/auth/login", map[string]string{"email": email, "password": pw})
	if s != http.StatusOK {
		t.Fatalf("login: %d", s)
	}
	second := body["device_token"].(string)

	if s, _ := e.call(http.MethodPost, "/auth/logout", second, nil); s != http.StatusNoContent {
		t.Fatalf("logout: %d", s)
	}
	if s, _ := e.call(http.MethodGet, "/accounts/me", second, nil); s != http.StatusUnauthorized {
		t.Fatalf("after logout: %d, want 401", s)
	}

	// Forgot password: unknown email looks the same, real email gets a code
	// that sets a new password and signs the old phone out.
	if s, _ := post("/auth/password/forgot", map[string]string{"email": "ghost@test.local"}); s != http.StatusNoContent {
		t.Fatalf("forgot unknown: %d, want 204", s)
	}
	if s, _ := post("/auth/password/forgot", map[string]string{"email": email}); s != http.StatusNoContent {
		t.Fatalf("forgot: %d", s)
	}
	reset := map[string]string{"email": email, "code": e.mail.codeFor(email), "new_password": "another-pass-1"}
	s, body = post("/auth/password/reset", reset)
	if s != http.StatusOK {
		t.Fatalf("reset: %d", s)
	}
	if s, _ := e.call(http.MethodGet, "/accounts/me", token, nil); s != http.StatusUnauthorized {
		t.Fatalf("old phone after reset: %d, want 401", s)
	}
	if s, _ := e.call(http.MethodGet, "/accounts/me", body["device_token"].(string), nil); s != http.StatusOK {
		t.Fatalf("new phone after reset: %d", s)
	}
	if s, _ := post("/auth/login", map[string]string{"email": email, "password": "another-pass-1"}); s != http.StatusOK {
		t.Fatalf("login with new password: %d", s)
	}
}

func TestFlowEmailCodeLocksAfterFiveWrongTries(t *testing.T) {
	e := newFlowEnv(t)
	const email = "lock@test.local"
	e.call(http.MethodPost, "/auth/register", "", map[string]string{"email": email, "password": "password-123"})
	good := e.mail.codeFor(email)
	for i := 0; i < 5; i++ {
		wrong := "000000"
		if good == wrong {
			wrong = "111111"
		}
		e.call(http.MethodPost, "/auth/register/verify", "", map[string]string{"email": email, "code": wrong})
	}
	if s, _ := e.call(http.MethodPost, "/auth/register/verify", "", map[string]string{"email": email, "code": good}); s != http.StatusBadRequest {
		t.Fatalf("right code after 5 wrong tries: %d, want 400", s)
	}
}

func TestFlowGoogle(t *testing.T) {
	e := newFlowEnv(t)
	s, body := e.call(http.MethodPost, "/auth/google", "", map[string]string{"id_token": "google-ok"})
	if s != http.StatusOK {
		t.Fatalf("google: %d", s)
	}
	first := body["device_token"].(string)
	s, body = e.call(http.MethodPost, "/auth/google", "", map[string]string{"id_token": "google-ok"})
	if s != http.StatusOK {
		t.Fatalf("google again: %d", s)
	}
	var count int
	if err := e.db.QueryRow(`SELECT COUNT(*) FROM users`).Scan(&count); err != nil || count != 1 {
		t.Fatalf("users after two google sign-ins: %d err %v, want 1", count, err)
	}
	if s, b := e.call(http.MethodGet, "/accounts/me", first, nil); s != http.StatusOK || b["has_google"] != true || b["has_password"] != false {
		t.Fatalf("me: %d %v", s, b)
	}
	if s, _ := e.call(http.MethodPost, "/auth/google", "", map[string]string{"id_token": "google-unverified"}); s != http.StatusUnauthorized {
		t.Fatalf("unverified email: %d, want 401", s)
	}
	if s, _ := e.call(http.MethodPost, "/auth/google", "", map[string]string{"id_token": "forged"}); s != http.StatusUnauthorized {
		t.Fatalf("forged token: %d, want 401", s)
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
