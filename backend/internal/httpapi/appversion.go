package httpapi

import (
	"encoding/json"
	"errors"
	"net/http"
	"net/url"
	"os"
	"regexp"
)

// WithAppRelease serves the latest app release described by the JSON file at
// path as GET /app/version (spec Decision #61). The file is written by
// scripts/release-android.ps1; it is read on every request so publishing a
// release needs no restart.
func WithAppRelease(path string) Option { return func(o *options) { o.releaseFile = path } }

// appRelease is the public description of the newest APK. It holds no secret.
type appRelease struct {
	Version     string `json:"version"`
	VersionCode int    `json:"version_code"`
	APKURL      string `json:"apk_url"`
	SHA256      string `json:"sha256"`
	Notes       string `json:"notes"`
}

var sha256Hex = regexp.MustCompile(`^[0-9a-f]{64}$`)

var errBadRelease = errors.New("invalid release file")

func readRelease(path string) (appRelease, error) {
	raw, err := os.ReadFile(path)
	if err != nil {
		return appRelease{}, err
	}
	var r appRelease
	if err := json.Unmarshal(raw, &r); err != nil {
		return appRelease{}, errBadRelease
	}
	u, err := url.Parse(r.APKURL)
	if err != nil || u.Scheme != "https" || u.Host == "" || r.VersionCode <= 0 || r.Version == "" || !sha256Hex.MatchString(r.SHA256) {
		return appRelease{}, errBadRelease
	}
	return r, nil
}

func appVersion(path string) http.HandlerFunc {
	return func(w http.ResponseWriter, _ *http.Request) {
		r, err := readRelease(path)
		if err != nil {
			writeError(w, http.StatusNotFound, "no release published")
			return
		}
		w.Header().Set("Content-Type", "application/json")
		w.Header().Set("Cache-Control", "no-cache")
		_ = json.NewEncoder(w).Encode(r)
	}
}
