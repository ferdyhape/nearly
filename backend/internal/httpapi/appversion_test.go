package httpapi

import (
	"net/http"
	"net/http/httptest"
	"os"
	"path/filepath"
	"strings"
	"testing"
)

const goodRelease = `{"version":"1.2.0","version_code":12,"apk_url":"https://example.com/nearly-1.2.0.apk","sha256":"` +
	"0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef" + `","notes":"Settings"}`

func getVersion(t *testing.T, opts ...Option) *httptest.ResponseRecorder {
	t.Helper()
	rec := httptest.NewRecorder()
	NewHandler(nil, nil, nil, opts...).ServeHTTP(rec, httptest.NewRequest(http.MethodGet, "/app/version", nil))
	return rec
}

func TestAppVersionServesPublishedRelease(t *testing.T) {
	path := filepath.Join(t.TempDir(), "release.json")
	if err := os.WriteFile(path, []byte(goodRelease), 0o600); err != nil {
		t.Fatal(err)
	}
	rec := getVersion(t, WithAppRelease(path))
	if rec.Code != http.StatusOK || !strings.Contains(rec.Body.String(), `"version_code":12`) {
		t.Fatalf("got %d %q, want 200 with the release", rec.Code, rec.Body.String())
	}
}

func TestAppVersionRejectsMissingOrUnsafeRelease(t *testing.T) {
	if rec := getVersion(t); rec.Code != http.StatusNotFound {
		t.Fatalf("no option: %d, want 404", rec.Code)
	}
	dir := t.TempDir()
	if rec := getVersion(t, WithAppRelease(filepath.Join(dir, "missing.json"))); rec.Code != http.StatusNotFound {
		t.Fatalf("missing file: %d, want 404", rec.Code)
	}
	bad := filepath.Join(dir, "bad.json")
	insecure := strings.Replace(goodRelease, "https://", "http://", 1)
	if err := os.WriteFile(bad, []byte(insecure), 0o600); err != nil {
		t.Fatal(err)
	}
	if rec := getVersion(t, WithAppRelease(bad)); rec.Code != http.StatusNotFound {
		t.Fatalf("http apk url: %d, want 404", rec.Code)
	}
}
