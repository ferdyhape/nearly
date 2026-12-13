package location

import (
	"testing"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/storage"
)

func TestVisitsOf(t *testing.T) {
	cafe := storage.Place{Name: "Cafe", Latitude: -6.2, Longitude: 106.8, RadiusM: 100}
	base := time.Date(2026, 12, 10, 8, 0, 0, 0, time.UTC)
	at := func(min int, lat float64) storage.LocationPoint {
		return storage.LocationPoint{Latitude: lat, Longitude: 106.8, RecordedAt: base.Add(time.Duration(min) * time.Minute)}
	}
	pts := []storage.LocationPoint{at(0, -6.3), at(10, -6.2), at(20, -6.2), at(30, -6.3), at(40, -6.2), at(50, -6.3), at(60, -6.2), at(70, -6.2)}
	got := VisitsOf(pts, []storage.Place{cafe})
	if len(got) != 2 {
		t.Fatalf("want 2 visits (a single point is not one), got %d: %+v", len(got), got)
	}
	if got[0].Ongoing || !got[1].Ongoing {
		t.Fatalf("only the last visit is ongoing: %+v", got)
	}
	if !got[0].From.Equal(base.Add(10*time.Minute)) || !got[0].To.Equal(base.Add(20*time.Minute)) {
		t.Fatalf("unexpected span: %+v", got[0])
	}
}
