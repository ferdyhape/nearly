// Package httpapi holds the thin HTTP handlers. Rules live in the service
// layer (added with the modules), not here.
package httpapi

import (
	_ "embed"
	"encoding/json"
	"net/http"

	"github.com/ferdyhape/nearly/backend/internal/location"
	"github.com/ferdyhape/nearly/backend/internal/pairing"
	"github.com/ferdyhape/nearly/backend/internal/profile"
	"github.com/ferdyhape/nearly/backend/internal/ratelimit"
)

// NewHandler returns the HTTP handler for the backend. pairingService is
// nil in tests that only exercise /healthz.
func NewHandler(pairingService *pairing.Service, locationService *location.Service, profileService *profile.Service, opts ...Option) http.Handler {
	var o options
	for _, opt := range opts {
		opt(&o)
	}
	mux := http.NewServeMux()
	mux.HandleFunc("GET /{$}", landing)
	mux.HandleFunc("GET /healthz", healthz)
	if o.releaseFile != "" {
		mux.HandleFunc("GET /app/version", appVersion(o.releaseFile))
	}

	if pairingService != nil {
		h := &pairingHandlers{service: pairingService}
		// Anything guessable (a link code, a password, an emailed code) is
		// rate limited per the engineering standards.
		guessLimiter := ratelimit.New(1, 5)

		if o.auth != nil {
			a := &authHandlers{service: o.auth}
			// Codes are also capped at 5 tries each, so this only blunts floods.
			authLimiter := ratelimit.New(1, 30)
			limited := func(f http.HandlerFunc) http.HandlerFunc {
				return authLimiter.Middleware(f).ServeHTTP
			}
			mux.HandleFunc("POST /auth/register", limited(a.register))
			mux.HandleFunc("POST /auth/register/verify", limited(a.verify))
			mux.HandleFunc("POST /auth/login", limited(a.login))
			mux.HandleFunc("POST /auth/google", limited(a.google))
			mux.HandleFunc("POST /auth/password/forgot", limited(a.forgot))
			mux.HandleFunc("POST /auth/password/reset", limited(a.reset))
			mux.HandleFunc("GET /accounts/me", h.requireAuth(a.me))
			mux.HandleFunc("POST /auth/logout", h.requireAuth(a.logout(h)))
		}

		mux.HandleFunc("POST /pairs/links", h.requireAuth(h.createLinkCode))
		mux.HandleFunc("POST /pairs/links/redeem",
			guessLimiter.Middleware(http.HandlerFunc(h.requireAuth(h.redeemLinkCode))).ServeHTTP)
		mux.HandleFunc("GET /pairs/me", h.requireAuth(h.getPair))
		mux.HandleFunc("DELETE /pairs/me", h.requireAuth(h.unlinkPair))
		if locationService != nil {
			l := &locationHandlers{service: locationService}
			mux.HandleFunc("POST /locations", h.requireAuth(l.record))
			mux.HandleFunc("GET /locations/partner", h.requireAuth(l.partner))
			if o.liveStream {
				mux.HandleFunc("GET /locations/partner/stream", h.requireAuth(l.partnerStream))
			}
			mux.HandleFunc("GET /locations/history", h.requireAuth(l.history))
			mux.HandleFunc("GET /locations/timeline", h.requireAuth(l.timeline))
			mux.HandleFunc("DELETE /locations/me", h.requireAuth(l.deleteMyData))
			mux.HandleFunc("GET /places", h.requireAuth(l.listPlaces))
			mux.HandleFunc("POST /places", h.requireAuth(l.savePlace))
			mux.HandleFunc("PUT /places/{id}", h.requireAuth(l.savePlace))
			mux.HandleFunc("DELETE /places/{id}", h.requireAuth(l.deletePlace))
			mux.HandleFunc("POST /places/events", h.requireAuth(l.placeEvent))
			mux.HandleFunc("GET /inbox", h.requireAuth(l.inbox))
			mux.HandleFunc("DELETE /inbox", h.requireAuth(l.ackInbox))
			mux.HandleFunc("PUT /push-token", h.requireAuth(l.setPushToken))
			mux.HandleFunc("DELETE /push-token", h.requireAuth(l.clearPushToken))
			mux.HandleFunc("GET /controls", h.requireAuth(l.writeControls))
			mux.HandleFunc("GET /settings", h.requireAuth(l.getSettings))
			mux.HandleFunc("PUT /settings", h.requireAuth(l.putSettings))
			mux.HandleFunc("PUT /controls/pause", h.requireAuth(l.pause))
			mux.HandleFunc("DELETE /controls/pause", h.requireAuth(l.resume))
			mux.HandleFunc("PUT /controls/retention", h.requireAuth(l.setRetention))
			mux.HandleFunc("POST /live", h.requireAuth(l.requestLive))
			mux.HandleFunc("DELETE /live", h.requireAuth(l.stopLive))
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

	return accessLog(mux)
}

//go:embed landing.html
var landingPage []byte

// landing is the only public web page: a soft pointer to the GitHub repository.
func landing(w http.ResponseWriter, _ *http.Request) {
	w.Header().Set("Content-Type", "text/html; charset=utf-8")
	w.Header().Set("Content-Security-Policy", "default-src 'none'; style-src 'unsafe-inline'; img-src data:")
	w.Header().Set("X-Content-Type-Options", "nosniff")
	_, _ = w.Write(landingPage)
}

func healthz(w http.ResponseWriter, _ *http.Request) {
	w.Header().Set("Content-Type", "application/json")
	_ = json.NewEncoder(w).Encode(map[string]string{"status": "ok"})
}
