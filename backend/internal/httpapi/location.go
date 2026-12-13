package httpapi

import (
	"encoding/json"
	"errors"
	"net/http"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/location"
)

// maxLocationBody caps an upload body; a full batch is far smaller.
const maxLocationBody = 64 << 10

type locationHandlers struct {
	service *location.Service
}

type pointJSON struct {
	Latitude   float64    `json:"latitude"`
	Longitude  float64    `json:"longitude"`
	AccuracyM  float32    `json:"accuracy_m"`
	RecordedAt time.Time  `json:"recorded_at"`
	BatteryPct *int       `json:"battery_pct,omitempty"`
	LastUsedAt *time.Time `json:"last_used_at,omitempty"`
}

type partnerJSON struct {
	Paused     bool       `json:"paused"`
	Latitude   float64    `json:"latitude,omitempty"`
	Longitude  float64    `json:"longitude,omitempty"`
	AccuracyM  float32    `json:"accuracy_m,omitempty"`
	RecordedAt *time.Time `json:"recorded_at,omitempty"`
	BatteryPct *int       `json:"battery_pct,omitempty"`
	LastUsedAt *time.Time `json:"last_used_at,omitempty"`
	Address    string     `json:"address,omitempty"`
	PlaceName  string     `json:"place_name,omitempty"`
	LiveUntil  *time.Time `json:"live_until,omitempty"`
	Movement   string     `json:"movement,omitempty"`
	Since      *time.Time `json:"stationary_since,omitempty"`
}

func toPoint(p pointJSON) location.Point {
	return location.Point{Latitude: p.Latitude, Longitude: p.Longitude, AccuracyM: p.AccuracyM,
		RecordedAt: p.RecordedAt, BatteryPct: p.BatteryPct, LastUsedAt: p.LastUsedAt}
}

func fromPoint(p location.Point) pointJSON {
	return pointJSON{Latitude: p.Latitude, Longitude: p.Longitude, AccuracyM: p.AccuracyM,
		RecordedAt: p.RecordedAt, BatteryPct: p.BatteryPct, LastUsedAt: p.LastUsedAt}
}

type recordLocationsRequest struct {
	Points []pointJSON `json:"points"`
}

// record handles F5/F6: the phone uploads one or more points, which may be
// older ones kept while it was offline.
func (h *locationHandlers) record(w http.ResponseWriter, r *http.Request) {
	var req recordLocationsRequest
	r.Body = http.MaxBytesReader(w, r.Body, maxLocationBody)
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		writeError(w, http.StatusBadRequest, "invalid request body")
		return
	}
	points := make([]location.Point, 0, len(req.Points))
	for _, p := range req.Points {
		points = append(points, toPoint(p))
	}

	err := h.service.Record(r.Context(), userIDFromContext(r.Context()), points)
	switch {
	case err == nil:
		w.WriteHeader(http.StatusNoContent)
	case errors.Is(err, location.ErrInvalidPoint):
		writeError(w, http.StatusBadRequest, "points are missing or out of range")
	case errors.Is(err, location.ErrNotPaired):
		writeError(w, http.StatusConflict, "not paired yet")
	default:
		writeError(w, http.StatusInternalServerError, "internal error")
	}
}

// partner handles F1-F3: the partner's latest point with its time and accuracy.
func (h *locationHandlers) partner(w http.ResponseWriter, r *http.Request) {
	p, err := h.service.PartnerLatest(r.Context(), userIDFromContext(r.Context()))
	if errors.Is(err, location.ErrNoLocation) {
		writeError(w, http.StatusNotFound, "partner has not shared a location yet")
		return
	}
	if err != nil {
		writeError(w, http.StatusInternalServerError, "internal error")
		return
	}
	writeJSON(w, http.StatusOK, toPartnerJSON(p))
}

func toPartnerJSON(p location.PartnerView) partnerJSON {
	if p.Paused {
		return partnerJSON{Paused: true}
	}
	out := partnerJSON{Latitude: p.Point.Latitude, Longitude: p.Point.Longitude, AccuracyM: p.Point.AccuracyM,
		RecordedAt: &p.Point.RecordedAt, BatteryPct: p.Point.BatteryPct, LastUsedAt: p.Point.LastUsedAt,
		Address: p.Address, PlaceName: p.PlaceName, Movement: p.Movement}
	if !p.StationarySince.IsZero() {
		out.Since = &p.StationarySince
	}
	if !p.LiveUntil.IsZero() {
		out.LiveUntil = &p.LiveUntil
	}
	return out
}
