package location

import (
	"testing"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/storage"
)

func pt(lat float64, minute int) storage.LocationPoint {
	base := time.Date(2026, 12, 10, 8, 0, 0, 0, time.UTC)
	return storage.LocationPoint{Latitude: lat, Longitude: 112.0, RecordedAt: base.Add(time.Duration(minute) * time.Minute)}
}

func TestMovementOf(t *testing.T) {
	// 0.003 degrees of latitude is about 330 m; 0.0005 is about 55 m.
	tests := []struct {
		name      string
		points    []storage.LocationPoint
		state     string
		dwellMins int
	}{
		{"single point says nothing", []storage.LocationPoint{pt(-7.0, 0)}, "", 0},
		{"moved over 200 m", []storage.LocationPoint{pt(-7.0, 0), pt(-7.003, 15)}, MovementMoving, 0},
		{"stayed under the dwell threshold", []storage.LocationPoint{pt(-7.0, 0), pt(-7.0005, 5)}, MovementStationary, 0},
		{"stayed 30 minutes", []storage.LocationPoint{pt(-7.0, 0), pt(-7.0003, 15), pt(-7.0005, 30)}, MovementStationary, 30},
		{"dwell restarts after leaving", []storage.LocationPoint{pt(-7.0, 0), pt(-7.01, 15), pt(-7.0102, 30), pt(-7.0103, 45)}, MovementStationary, 30},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			state, since := MovementOf(tc.points)
			if state != tc.state {
				t.Fatalf("state = %q, want %q", state, tc.state)
			}
			if tc.dwellMins == 0 && !since.IsZero() {
				t.Fatalf("unexpected dwell %v", since)
			}
			if tc.dwellMins > 0 {
				got := tc.points[len(tc.points)-1].RecordedAt.Sub(since)
				if got != time.Duration(tc.dwellMins)*time.Minute {
					t.Fatalf("dwell = %v, want %d min", got, tc.dwellMins)
				}
			}
		})
	}
}
