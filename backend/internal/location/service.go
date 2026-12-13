// Package location implements the Location & Map module (PRD 02): storing a
// partner's recorded positions and reading the other partner's latest one.
package location

import (
	"context"
	"errors"
	"fmt"
	"math"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/storage"
)

const (
	// MaxBatch bounds one upload; a phone catching up after being offline
	// sends several batches.
	MaxBatch = 100

	maxFutureSkew = 5 * time.Minute
	maxAccuracyM  = 100_000
	maxLatitude   = 90
	maxLongitude  = 180
)

// Errors a handler maps to an HTTP status.
var (
	ErrNotPaired    = errors.New("location: user is not paired")
	ErrInvalidPoint = errors.New("location: invalid point")
	ErrNoLocation   = errors.New("location: partner has not shared a location yet")
)

// Point is one position as reported by a phone.
type Point struct {
	Latitude   float64
	Longitude  float64
	AccuracyM  float32
	RecordedAt time.Time
	BatteryPct *int
	LastUsedAt *time.Time
}

// Service holds the Location & Map rules.
type Service struct {
	pairs     *storage.PairingStore
	locations *storage.LocationStore
	controls  *storage.ControlsStore
	geocoder  Geocoder
	now       func() time.Time
	waker     Waker
}

// Waker wakes a phone so it pulls its inbox. The message carries no content.
type Waker interface {
	Wake(ctx context.Context, token string) error
}

// SetWaker enables push wake-ups; without one, phones only pull on their own.
func (s *Service) SetWaker(w Waker) { s.waker = w }

// NewService builds a Service. pairs resolves a user's active pair; the
// points themselves are only ever stored under that pair.
func NewService(pairs *storage.PairingStore, locations *storage.LocationStore, controls *storage.ControlsStore, geocoder Geocoder) *Service {
	return &Service{pairs: pairs, locations: locations, controls: controls, geocoder: geocoder, now: time.Now}
}

// Record stores points reported by userID for their active pair (F5, F6).
func (s *Service) Record(ctx context.Context, userID string, points []Point) error {
	if len(points) == 0 || len(points) > MaxBatch {
		return fmt.Errorf("%w: a batch holds 1 to %d points", ErrInvalidPoint, MaxBatch)
	}
	latest := s.now().Add(maxFutureSkew)
	stored := make([]storage.LocationPoint, 0, len(points))
	for _, p := range points {
		if err := validate(p, latest); err != nil {
			return err
		}
		stored = append(stored, storage.LocationPoint{
			Latitude:   p.Latitude,
			Longitude:  p.Longitude,
			AccuracyM:  p.AccuracyM,
			RecordedAt: p.RecordedAt.UTC().Truncate(time.Millisecond),
			BatteryPct: p.BatteryPct,
			LastUsedAt: p.LastUsedAt,
		})
	}

	pair, err := s.pairs.ActivePairForUser(ctx, userID)
	if errors.Is(err, storage.ErrNotFound) {
		return ErrNotPaired
	}
	if err != nil {
		return fmt.Errorf("find active pair: %w", err)
	}
	// While paused nothing is stored (PRD 08, spec Decision #19).
	if st, err := s.controls.Pause(ctx, userID); err == nil && st.Paused {
		return nil
	}
	prev, prevErr := s.locations.LatestPoint(ctx, userID)
	if err := s.locations.InsertPoints(ctx, pair.ID, userID, stored); err != nil {
		return fmt.Errorf("store points: %w", err)
	}
	s.alertLowBattery(ctx, userID, prev, prevErr == nil, stored)
	return nil
}

// PurgeExpired removes points older than each pair's retention setting
// (spec Decisions #4, #9, #15) and returns how many were removed.
func (s *Service) PurgeExpired(ctx context.Context) (int64, error) {
	return s.locations.DeleteExpiredPoints(ctx)
}

func validate(p Point, latest time.Time) error {
	switch {
	case math.IsNaN(p.Latitude) || math.Abs(p.Latitude) > maxLatitude:
		return fmt.Errorf("%w: latitude out of range", ErrInvalidPoint)
	case math.IsNaN(p.Longitude) || math.Abs(p.Longitude) > maxLongitude:
		return fmt.Errorf("%w: longitude out of range", ErrInvalidPoint)
	case p.AccuracyM != p.AccuracyM || p.AccuracyM < 0 || p.AccuracyM > maxAccuracyM:
		return fmt.Errorf("%w: accuracy out of range", ErrInvalidPoint)
	case p.RecordedAt.IsZero() || p.RecordedAt.After(latest):
		return fmt.Errorf("%w: recorded_at missing or in the future", ErrInvalidPoint)
	}
	return nil
}
