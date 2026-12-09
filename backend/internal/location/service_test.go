package location

import (
	"errors"
	"math"
	"testing"
	"time"
)

func TestValidate(t *testing.T) {
	now := time.Date(2026, 12, 10, 8, 0, 0, 0, time.UTC)
	latest := now.Add(maxFutureSkew)
	good := Point{Latitude: -6.2, Longitude: 106.8, AccuracyM: 20, RecordedAt: now}

	tests := []struct {
		name    string
		mutate  func(*Point)
		wantErr bool
	}{
		{"valid point", func(*Point) {}, false},
		{"latitude too high", func(p *Point) { p.Latitude = 90.5 }, true},
		{"longitude too low", func(p *Point) { p.Longitude = -181 }, true},
		{"latitude NaN", func(p *Point) { p.Latitude = math.NaN() }, true},
		{"accuracy NaN", func(p *Point) { p.AccuracyM = float32(math.NaN()) }, true},
		{"negative accuracy", func(p *Point) { p.AccuracyM = -1 }, true},
		{"accuracy too large", func(p *Point) { p.AccuracyM = maxAccuracyM + 1 }, true},
		{"missing time", func(p *Point) { p.RecordedAt = time.Time{} }, true},
		{"time in the future", func(p *Point) { p.RecordedAt = latest.Add(time.Second) }, true},
		{"time within allowed skew", func(p *Point) { p.RecordedAt = latest }, false},
	}
	for _, tc := range tests {
		t.Run(tc.name, func(t *testing.T) {
			p := good
			tc.mutate(&p)
			err := validate(p, latest)
			if tc.wantErr && !errors.Is(err, ErrInvalidPoint) {
				t.Fatalf("want ErrInvalidPoint, got %v", err)
			}
			if !tc.wantErr && err != nil {
				t.Fatalf("want no error, got %v", err)
			}
		})
	}
}
