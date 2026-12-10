// Package httpapi holds the thin HTTP handlers. Rules live in the service
// layer (added with the modules), not here.
package httpapi

import (
	"encoding/json"
	"net/http"

	"github.com/ferdyhape/nearly/backend/internal/location"
	"github.com/ferdyhape/nearly/backend/internal/pairing"
	"github.com/ferdyhape/nearly/backend/internal/profile"
	"github.com/ferdyhape/nearly/backend/internal/ratelimit"
)

// NewHandler returns the HTTP handler for the backend. pairingService is
// nil in tests that only exercise /healthz.
func NewHandler(pairingService *pairing.Service, locationService *location.Service, profileService *profile.Service) http.Handler {
	mux := http.NewServeMux()
	mux.HandleFunc("GET /healthz", healthz)

	if pairingService != nil {
		h := &pairingHandlers{service: pairingService}
		// Guessable secrets (a link code, eventually a recovery key) are
		// rate limited per the engineering standards.
		guessLimiter := ratelimit.New(1, 5)

		mux.HandleFunc("POST /accounts", guessLimiter.Middleware(http.HandlerFunc(h.createAccount)).ServeHTTP)
		mux.HandleFunc("POST /pairs/links", h.requireAuth(h.createLinkCode))
		mux.HandleFunc("POST /pairs/links/redeem",
			guessLimiter.Middleware(http.HandlerFunc(h.requireAuth(h.redeemLinkCode))).ServeHTTP)
		mux.HandleFunc("GET /pairs/me", h.requireAuth(h.getPair))
		mux.HandleFunc("DELETE /pairs/me", h.requireAuth(h.unlinkPair))
		mux.HandleFunc("POST /devices/recovery",
			guessLimiter.Middleware(http.HandlerFunc(h.recoverDevice)).ServeHTTP)

		if locationService != nil {
			l := &locationHandlers{service: locationService}
			mux.HandleFunc("POST /locations", h.requireAuth(l.record))
			mux.HandleFunc("GET /locations/partner", h.requireAuth(l.partner))
			mux.HandleFunc("GET /locations/history", h.requireAuth(l.history))
			mux.HandleFunc("DELETE /locations/me", h.requireAuth(l.deleteMyData))
			mux.HandleFunc("GET /places", h.requireAuth(l.listPlaces))
			mux.HandleFunc("POST /places", h.requireAuth(l.savePlace))
			mux.HandleFunc("PUT /places/{id}", h.requireAuth(l.savePlace))
			mux.HandleFunc("DELETE /places/{id}", h.requireAuth(l.deletePlace))
			mux.HandleFunc("POST /places/events", h.requireAuth(l.placeEvent))
			mux.HandleFunc("GET /inbox", h.requireAuth(l.inbox))
			mux.HandleFunc("DELETE /inbox", h.requireAuth(l.ackInbox))
			mux.HandleFunc("GET /controls", h.requireAuth(l.writeControls))
			mux.HandleFunc("PUT /controls/pause", h.requireAuth(l.pause))
			mux.HandleFunc("DELETE /controls/pause", h.requireAuth(l.resume))
			mux.HandleFunc("PUT /controls/retention", h.requireAuth(l.setRetention))
			mux.HandleFunc("POST /live", h.requireAuth(l.requestLive))
		}

		if profileService != nil {
			p := &profileHandlers{service: profileService}
			mux.HandleFunc("GET /profile/me", h.requireAuth(p.me))
			mux.HandleFunc("PUT /profile/me", h.requireAuth(p.setName))
			mux.HandleFunc("GET /profile/partner", h.requireAuth(p.partner))
			mux.HandleFunc("PUT /profile/photo", h.requireAuth(p.setPhoto))
			mux.HandleFunc("DELETE /profile/photo", h.requireAuth(p.deletePhoto))
			mux.HandleFunc("GET /profile/me/photo", h.requireAuth(p.myPhoto))
			mux.HandleFunc("GET /profile/partner/photo", h.requireAuth(p.partnerPhoto))
		}

		if profileService != nil {
			p := &profileHandlers{service: profileService}
			mux.HandleFunc("GET /profile/me", h.requireAuth(p.me))
			mux.HandleFunc("PUT /profile/me", h.requireAuth(p.setName))
			mux.HandleFunc("GET /profile/partner", h.requireAuth(p.partner))
			mux.HandleFunc("PUT /profile/photo", h.requireAuth(p.setPhoto))
			mux.HandleFunc("DELETE /profile/photo", h.requireAuth(p.deletePhoto))
			mux.HandleFunc("GET /profile/me/photo", h.requireAuth(p.myPhoto))
			mux.HandleFunc("GET /profile/partner/photo", h.requireAuth(p.partnerPhoto))
		}
	}

	return mux
}

func healthz(w http.ResponseWriter, _ *http.Request) {
	w.Header().Set("Content-Type", "application/json")
	_ = json.NewEncoder(w).Encode(map[string]string{"status": "ok"})
}
