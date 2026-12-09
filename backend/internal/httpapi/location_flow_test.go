package httpapi

import (
	"context"
	"net/http"
	"testing"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/storage"
)

func point(lat, lon float64, at time.Time) map[string]any {
	return map[string]any{"latitude": lat, "longitude": lon, "accuracy_m": 12.5, "recorded_at": at.UTC().Format(time.RFC3339Nano)}
}

func (e *flowEnv) upload(a account, points ...map[string]any) int {
	e.t.Helper()
	status, _ := e.call(http.MethodPost, "/locations", a.token, map[string]any{"points": points})
	return status
}

func TestFlowLocationShareAndRead(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()

	if status, _ := e.call(http.MethodGet, "/locations/partner", b.token, nil); status != http.StatusNotFound {
		t.Fatalf("before any point: %d, want 404", status)
	}

	now := time.Now()
	// An offline batch: the newest point wins regardless of order sent.
	if got := e.upload(a, point(-6.2, 106.8, now.Add(-20*time.Minute)), point(-6.3, 106.9, now.Add(-5*time.Minute)), point(-6.1, 106.7, now.Add(-40*time.Minute))); got != http.StatusNoContent {
		t.Fatalf("upload: %d, want 204", got)
	}
	// Retrying the same batch must not fail or duplicate.
	if got := e.upload(a, point(-6.3, 106.9, now.Add(-5*time.Minute))); got != http.StatusNoContent {
		t.Fatalf("retry: %d, want 204", got)
	}

	status, body := e.call(http.MethodGet, "/locations/partner", b.token, nil)
	if status != http.StatusOK {
		t.Fatalf("partner read: %d, want 200", status)
	}
	if body["latitude"].(float64) != -6.3 || body["longitude"].(float64) != 106.9 || body["accuracy_m"].(float64) != 12.5 {
		t.Fatalf("unexpected point: %v", body)
	}

	// A user never reads their own point as the partner's.
	if status, _ := e.call(http.MethodGet, "/locations/partner", a.token, nil); status != http.StatusNotFound {
		t.Fatalf("own read: %d, want 404", status)
	}
}

func TestFlowLocationValidationAndAuth(t *testing.T) {
	e := newFlowEnv(t)
	a, _ := e.pairTwo()
	solo := e.newAccount()
	now := time.Now()

	for name, p := range map[string]map[string]any{
		"latitude too big":    point(91, 0, now),
		"longitude too big":   point(0, 181, now),
		"future time":         point(0, 0, now.Add(time.Hour)),
		"negative accuracy":   {"latitude": 0.0, "longitude": 0.0, "accuracy_m": -1.0, "recorded_at": now.UTC().Format(time.RFC3339)},
		"missing recorded_at": {"latitude": 0.0, "longitude": 0.0, "accuracy_m": 1.0},
	} {
		if got := e.upload(a, p); got != http.StatusBadRequest {
			t.Errorf("%s: %d, want 400", name, got)
		}
	}
	if got := e.upload(a); got != http.StatusBadRequest {
		t.Errorf("empty batch: %d, want 400", got)
	}
	if got := e.upload(solo, point(0, 0, now)); got != http.StatusConflict {
		t.Errorf("unpaired upload: %d, want 409", got)
	}
	if status, _ := e.call(http.MethodPost, "/locations", "", nil); status != http.StatusUnauthorized {
		t.Errorf("no token: %d, want 401", status)
	}
}

func TestFlowLocationUnlinkAndRetention(t *testing.T) {
	e := newFlowEnv(t)
	a, b := e.pairTwo()
	if got := e.upload(a, point(1, 1, time.Now().Add(-time.Minute))); got != http.StatusNoContent {
		t.Fatalf("upload: %d", got)
	}
	// An old point is purged by the retention rule; a fresh one stays.
	if _, err := e.db.Exec(`INSERT INTO location_points (pair_id, user_id, latitude, longitude, accuracy_m, recorded_at)
		SELECT pair_id, user_id, 2, 2, 5, ? FROM location_points LIMIT 1`, time.Now().UTC().AddDate(0, 0, -45)); err != nil {
		t.Fatalf("seed old point: %v", err)
	}
	if _, err := storage.NewLocationStore(e.db).DeleteExpiredPoints(context.Background()); err != nil {
		t.Fatalf("purge: %v", err)
	}
	var n int
	if err := e.db.QueryRow(`SELECT COUNT(*) FROM location_points`).Scan(&n); err != nil || n != 1 {
		t.Fatalf("points after purge: %d (err %v), want 1", n, err)
	}

	if status, _ := e.call(http.MethodDelete, "/pairs/me", a.token, nil); status != http.StatusNoContent {
		t.Fatalf("unlink: %d", status)
	}
	if status, _ := e.call(http.MethodGet, "/locations/partner", b.token, nil); status != http.StatusNotFound {
		t.Fatalf("after unlink: %d, want 404", status)
	}
}
