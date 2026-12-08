// Package httpapi holds the thin HTTP handlers. Rules live in the service
// layer (added with the modules), not here.
package httpapi

import (
	"encoding/json"
	"net/http"
)

// NewHandler returns the HTTP handler for the backend.
func NewHandler() http.Handler {
	mux := http.NewServeMux()
	mux.HandleFunc("GET /healthz", healthz)
	return mux
}

func healthz(w http.ResponseWriter, _ *http.Request) {
	w.Header().Set("Content-Type", "application/json")
	_ = json.NewEncoder(w).Encode(map[string]string{"status": "ok"})
}
