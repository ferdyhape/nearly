package location

import (
	"time"

	"github.com/ferdyhape/nearly/backend/internal/storage"
)

const (
	// movingStepM is how far the partner must move between two updates to count
	// as moving (PRD 05, Decision #25).
	movingStepM = 200.0
	// dwellAfter is how long they must stay in one place before a dwell time is shown.
	dwellAfter = 10 * time.Minute
	// movementWindow bounds how far back recorded points are read.
	movementWindow = 12 * time.Hour
	movementLimit  = 500
)

// Movement states; empty means "not enough points to say" (Decision #8).
const (
	MovementMoving     = "moving"
	MovementStationary = "stationary"
)

// MovementOf derives the status from recorded points, oldest first. It needs
// at least two points and never claims anything from a single one.
func MovementOf(points []storage.LocationPoint) (state string, stationarySince time.Time) {
	n := len(points)
	if n < 2 {
		return "", time.Time{}
	}
	latest := points[n-1]
	if distanceM(points[n-2].Latitude, points[n-2].Longitude, latest.Latitude, latest.Longitude) > movingStepM {
		return MovementMoving, time.Time{}
	}
	since := latest.RecordedAt
	for i := n - 2; i >= 0; i-- {
		p := points[i]
		if distanceM(p.Latitude, p.Longitude, latest.Latitude, latest.Longitude) > movingStepM {
			break
		}
		since = p.RecordedAt
	}
	if latest.RecordedAt.Sub(since) < dwellAfter {
		return MovementStationary, time.Time{}
	}
	return MovementStationary, since
}
