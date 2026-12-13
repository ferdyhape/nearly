package httpapi

import (
	"encoding/json"
	"errors"
	"net/http"
	"strconv"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/location"
)

type placeJSON struct {
	ID          string  `json:"id,omitempty"`
	Name        string  `json:"name"`
	Latitude    float64 `json:"latitude"`
	Longitude   float64 `json:"longitude"`
	RadiusM     int     `json:"radius_m"`
	Icon        string  `json:"icon,omitempty"`
	CreatedByMe bool    `json:"created_by_me"`
}

func toPlaceJSON(p location.Place, uid string) placeJSON {
	return placeJSON{ID: p.ID, Name: p.Name, Latitude: p.Latitude, Longitude: p.Longitude,
		RadiusM: p.RadiusM, Icon: p.Icon, CreatedByMe: p.CreatedBy == uid}
}

type controlsJSON struct {
	Paused    bool       `json:"paused"`
	Until     *time.Time `json:"until,omitempty"`
	LiveUntil *time.Time `json:"live_until,omitempty"`
	Retention int        `json:"retention_days"`
}

func decode(w http.ResponseWriter, r *http.Request, v any) bool {
	r.Body = http.MaxBytesReader(w, r.Body, 8<<10)
	if err := json.NewDecoder(r.Body).Decode(v); err != nil {
		writeError(w, http.StatusBadRequest, "invalid request body")
		return false
	}
	return true
}

// fail maps a service error to an HTTP status.
func fail(w http.ResponseWriter, err error) {
	switch {
	case errors.Is(err, location.ErrInvalidPlace), errors.Is(err, location.ErrBadSettings), errors.Is(err, location.ErrBadPause), errors.Is(err, location.ErrBadRetention), errors.Is(err, location.ErrBadPushToken):
		writeError(w, http.StatusBadRequest, err.Error())
	case errors.Is(err, location.ErrNotPaired):
		writeError(w, http.StatusConflict, "not paired yet")
	case errors.Is(err, location.ErrNoPlace):
		writeError(w, http.StatusNotFound, "place not found")
	case errors.Is(err, location.ErrTooManyPlace):
		writeError(w, http.StatusConflict, "too many places")
	case errors.Is(err, location.ErrPaused):
		writeError(w, http.StatusConflict, "your sharing is paused")
	case errors.Is(err, location.ErrPartnerPause):
		writeError(w, http.StatusLocked, "partner has paused sharing")
	default:
		writeError(w, http.StatusInternalServerError, "internal error")
	}
}

func (h *locationHandlers) uid(r *http.Request) string { return userIDFromContext(r.Context()) }

func (h *locationHandlers) listPlaces(w http.ResponseWriter, r *http.Request) {
	places, err := h.service.Places(r.Context(), h.uid(r))
	if err != nil {
		fail(w, err)
		return
	}
	out := make([]placeJSON, 0, len(places))
	for _, p := range places {
		out = append(out, toPlaceJSON(p, h.uid(r)))
	}
	writeJSON(w, http.StatusOK, map[string]any{"places": out})
}

func (h *locationHandlers) savePlace(w http.ResponseWriter, r *http.Request) {
	var req placeJSON
	if !decode(w, r, &req) {
		return
	}
	in := location.PlaceInput{Name: req.Name, Latitude: req.Latitude, Longitude: req.Longitude, RadiusM: req.RadiusM, Icon: req.Icon}
	var p location.Place
	var err error
	status := http.StatusOK
	if id := r.PathValue("id"); id != "" {
		p, err = h.service.UpdatePlace(r.Context(), h.uid(r), id, in)
	} else {
		p, err = h.service.AddPlace(r.Context(), h.uid(r), in)
		status = http.StatusCreated
	}
	if err != nil {
		fail(w, err)
		return
	}
	writeJSON(w, status, toPlaceJSON(p, h.uid(r)))
}

func (h *locationHandlers) deletePlace(w http.ResponseWriter, r *http.Request) {
	if err := h.service.DeletePlace(r.Context(), h.uid(r), r.PathValue("id")); err != nil {
		fail(w, err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *locationHandlers) placeEvent(w http.ResponseWriter, r *http.Request) {
	var req struct {
		PlaceID string `json:"place_id"`
		Event   string `json:"event"`
	}
	if !decode(w, r, &req) {
		return
	}
	if err := h.service.PlaceEvent(r.Context(), h.uid(r), req.PlaceID, req.Event); err != nil {
		fail(w, err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *locationHandlers) inbox(w http.ResponseWriter, r *http.Request) {
	items, err := h.service.Inbox(r.Context(), h.uid(r))
	if err != nil {
		fail(w, err)
		return
	}
	type item struct {
		ID        int64     `json:"id"`
		Kind      string    `json:"kind"`
		Body      string    `json:"body"`
		CreatedAt time.Time `json:"created_at"`
	}
	out := make([]item, 0, len(items))
	for _, i := range items {
		out = append(out, item{i.ID, i.Kind, i.Body, i.CreatedAt})
	}
	writeJSON(w, http.StatusOK, map[string]any{"items": out})
}

func (h *locationHandlers) setPushToken(w http.ResponseWriter, r *http.Request) {
	var req struct {
		Token string `json:"token"`
	}
	if !decode(w, r, &req) {
		return
	}
	if err := h.service.SetPushToken(r.Context(), h.uid(r), req.Token); err != nil {
		fail(w, err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *locationHandlers) clearPushToken(w http.ResponseWriter, r *http.Request) {
	if err := h.service.ClearPushToken(r.Context(), h.uid(r)); err != nil {
		fail(w, err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *locationHandlers) ackInbox(w http.ResponseWriter, r *http.Request) {
	upTo, err := strconv.ParseInt(r.URL.Query().Get("up_to"), 10, 64)
	if err != nil || upTo < 0 {
		writeError(w, http.StatusBadRequest, "up_to is required")
		return
	}
	if err := h.service.AckInbox(r.Context(), h.uid(r), upTo); err != nil {
		fail(w, err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *locationHandlers) writeControls(w http.ResponseWriter, r *http.Request) {
	c, err := h.service.MyControls(r.Context(), h.uid(r))
	if err != nil {
		fail(w, err)
		return
	}
	out := controlsJSON{Paused: c.Paused, Until: c.Until, Retention: c.RetentionDays}
	if !c.LiveUntil.IsZero() {
		out.LiveUntil = &c.LiveUntil
	}
	writeJSON(w, http.StatusOK, out)
}

type settingsJSON struct {
	NotifyArrive  bool `json:"notify_arrive"`
	NotifyLeave   bool `json:"notify_leave"`
	NotifyBattery bool `json:"notify_battery"`
	NotifyLive    bool `json:"notify_live"`
	LowBatteryPct int  `json:"low_battery_pct"`
}

func (h *locationHandlers) getSettings(w http.ResponseWriter, r *http.Request) {
	u, err := h.service.MySettings(r.Context(), h.uid(r))
	if err != nil {
		fail(w, err)
		return
	}
	writeJSON(w, http.StatusOK, settingsJSON(u))
}

func (h *locationHandlers) putSettings(w http.ResponseWriter, r *http.Request) {
	var req settingsJSON
	if !decode(w, r, &req) {
		return
	}
	u, err := h.service.SaveSettings(r.Context(), h.uid(r), location.Settings(req))
	if err != nil {
		fail(w, err)
		return
	}
	writeJSON(w, http.StatusOK, settingsJSON(u))
}

func (h *locationHandlers) pause(w http.ResponseWriter, r *http.Request) {
	var req struct {
		Minutes int `json:"minutes"`
	}
	if !decode(w, r, &req) {
		return
	}
	if err := h.service.Pause(r.Context(), h.uid(r), req.Minutes); err != nil {
		fail(w, err)
		return
	}
	h.writeControls(w, r)
}

func (h *locationHandlers) setRetention(w http.ResponseWriter, r *http.Request) {
	var req struct {
		Days int `json:"days"`
	}
	if !decode(w, r, &req) {
		return
	}
	if err := h.service.SetRetention(r.Context(), h.uid(r), req.Days); err != nil {
		fail(w, err)
		return
	}
	h.writeControls(w, r)
}

func (h *locationHandlers) resume(w http.ResponseWriter, r *http.Request) {
	if err := h.service.Resume(r.Context(), h.uid(r)); err != nil {
		fail(w, err)
		return
	}
	h.writeControls(w, r)
}

func (h *locationHandlers) requestLive(w http.ResponseWriter, r *http.Request) {
	until, started, err := h.service.RequestLive(r.Context(), h.uid(r))
	if err != nil {
		fail(w, err)
		return
	}
	writeJSON(w, http.StatusOK, map[string]any{"started": started, "live_until": until})
}

func (h *locationHandlers) stopLive(w http.ResponseWriter, r *http.Request) {
	if err := h.service.StopLive(r.Context(), h.uid(r)); err != nil {
		fail(w, err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *locationHandlers) history(w http.ResponseWriter, r *http.Request) {
	hours, _ := strconv.Atoi(r.URL.Query().Get("hours"))
	pts, err := h.service.History(r.Context(), h.uid(r), r.URL.Query().Get("who"), hours)
	if err != nil {
		fail(w, err)
		return
	}
	out := make([]pointJSON, 0, len(pts))
	for _, p := range pts {
		out = append(out, fromPoint(p))
	}
	writeJSON(w, http.StatusOK, map[string]any{"points": out})
}

type visitJSON struct {
	Place   string    `json:"place"`
	From    time.Time `json:"from"`
	To      time.Time `json:"to"`
	Ongoing bool      `json:"ongoing"`
}

func (h *locationHandlers) timeline(w http.ResponseWriter, r *http.Request) {
	hours, _ := strconv.Atoi(r.URL.Query().Get("hours"))
	visits, err := h.service.Timeline(r.Context(), h.uid(r), r.URL.Query().Get("who"), hours)
	if err != nil {
		fail(w, err)
		return
	}
	out := make([]visitJSON, 0, len(visits))
	for _, v := range visits {
		out = append(out, visitJSON{Place: v.Place, From: v.From, To: v.To, Ongoing: v.Ongoing})
	}
	writeJSON(w, http.StatusOK, map[string]any{"visits": out})
}

func (h *locationHandlers) deleteMyData(w http.ResponseWriter, r *http.Request) {
	if err := h.service.DeleteMyData(r.Context(), h.uid(r)); err != nil {
		fail(w, err)
		return
	}
	w.WriteHeader(http.StatusNoContent)
}
