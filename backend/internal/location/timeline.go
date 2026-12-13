package location

import (
	"context"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/storage"
)

// minVisitPoints is how many consecutive points inside a place count as a
// visit; one point alone never does (spec Decision #8).
const minVisitPoints = 2

// Visit is a stay at a saved place, derived from stored points only. It is
// computed on request and stored nowhere, so it follows the retention setting.
type Visit struct {
	Place   string
	From    time.Time
	To      time.Time
	Ongoing bool
}

// VisitsOf turns points (oldest first) into stays at the given places.
func VisitsOf(points []storage.LocationPoint, places []storage.Place) []Visit {
	var out []Visit
	var cur *Visit
	count := 0
	flush := func() {
		if cur != nil && count >= minVisitPoints {
			out = append(out, *cur)
		}
		cur, count = nil, 0
	}
	for _, p := range points {
		name := placeAt(places, p.Latitude, p.Longitude)
		if name == "" {
			flush()
			continue
		}
		if cur != nil && cur.Place != name {
			flush()
		}
		if cur == nil {
			cur = &Visit{Place: name, From: p.RecordedAt}
		}
		cur.To = p.RecordedAt
		count++
	}
	if cur != nil && count >= minVisitPoints {
		cur.Ongoing = true
		out = append(out, *cur)
	}
	return out
}

// Timeline lists the stays of userID or their partner over the last hours,
// oldest first. who is "me" or "partner".
func (s *Service) Timeline(ctx context.Context, userID, who string, hours int) ([]Visit, error) {
	pair, err := s.pairOf(ctx, userID)
	if err != nil {
		return nil, err
	}
	target := userID
	if who == "partner" {
		if st, err := s.controls.Pause(ctx, pair.UserID); err == nil && st.Paused {
			return nil, ErrPartnerPause
		}
		target = pair.UserID
	}
	if hours < 1 || hours > 24*180 {
		hours = 24
	}
	pts, err := s.locations.PointsSince(ctx, target, s.now().Add(-time.Duration(hours)*time.Hour), maxHistory)
	if err != nil {
		return nil, err
	}
	places, err := s.controls.ListPlaces(ctx, pair.PairID)
	if err != nil {
		return nil, err
	}
	return VisitsOf(pts, places), nil
}
