package httpapi

import (
	"encoding/json"
	"errors"
	"fmt"
	"net/http"
	"time"

	"github.com/ferdyhape/nearly/backend/internal/auth"
	"github.com/ferdyhape/nearly/backend/internal/location"
)

// Option tunes the handler at start-up.
type Option func(*options)

type options struct {
	liveStream  bool
	releaseFile string
	auth        *auth.Service
}

// WithAuth turns on the sign-in routes (spec Decision #62).
func WithAuth(s *auth.Service) Option { return func(o *options) { o.auth = s } }

// WithLiveStream turns on the optional live stream (spec Decision #59). It
// is off by default; clients fall back to polling when it is missing.
func WithLiveStream() Option { return func(o *options) { o.liveStream = true } }

const (
	streamTick    = time.Second
	streamPing    = 25 * time.Second
	streamMaxLife = 6 * time.Minute
)

// partnerStream pushes the partner's latest point as server-sent events,
// only when it changes, and closes after streamMaxLife so a forgotten
// connection cannot stay open (a live session lasts 5 minutes).
func (h *locationHandlers) partnerStream(w http.ResponseWriter, r *http.Request) {
	rc := http.NewResponseController(w)
	uid := userIDFromContext(r.Context())
	if _, err := h.service.PartnerLatest(r.Context(), uid); err != nil && !errors.Is(err, location.ErrNoLocation) {
		writeError(w, http.StatusConflict, "not paired yet")
		return
	}
	hd := w.Header()
	hd.Set("Content-Type", "text/event-stream")
	hd.Set("Cache-Control", "no-cache")
	hd.Set("X-Accel-Buffering", "no")
	w.WriteHeader(http.StatusOK)
	_ = rc.Flush()

	tick := time.NewTicker(streamTick)
	defer tick.Stop()
	deadline := time.NewTimer(streamMaxLife)
	defer deadline.Stop()
	lastPing := time.Now()
	var last string
	for {
		select {
		case <-r.Context().Done():
			return
		case <-deadline.C:
			return
		case <-tick.C:
		}
		p, err := h.service.PartnerLatest(r.Context(), uid)
		var payload string
		switch {
		case errors.Is(err, location.ErrNoLocation):
			payload = ""
		case err != nil:
			return
		default:
			raw, _ := json.Marshal(toPartnerJSON(p))
			payload = string(raw)
		}
		if payload != "" && payload != last {
			last = payload
			if _, err := fmt.Fprintf(w, "event: point\ndata: %s\n\n", payload); err != nil {
				return
			}
			lastPing = time.Now()
			_ = rc.Flush()
		} else if time.Since(lastPing) >= streamPing {
			if _, err := fmt.Fprint(w, ": ping\n\n"); err != nil {
				return
			}
			lastPing = time.Now()
			_ = rc.Flush()
		}
	}
}
