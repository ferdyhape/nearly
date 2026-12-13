package httpapi

import (
	"context"
	"log"
	"net/http"
	"time"
)

type requestInfo struct {
	userID string
}

type requestInfoKey struct{}

// noteUser lets requireAuth tell the access log who made the request.
func noteUser(ctx context.Context, userID string) {
	if info, ok := ctx.Value(requestInfoKey{}).(*requestInfo); ok {
		info.userID = userID
	}
}

type statusRecorder struct {
	http.ResponseWriter
	status int
}

func (s *statusRecorder) WriteHeader(code int) {
	s.status = code
	s.ResponseWriter.WriteHeader(code)
}

// Unwrap lets http.ResponseController reach the real writer (streaming).
func (s *statusRecorder) Unwrap() http.ResponseWriter { return s.ResponseWriter }

// accessLog writes one line per request: method, path, status, duration and
// the user id. It never records the query string, headers, bodies, tokens or
// coordinates. It is an operational log kept for seven days (spec Decision
// #56); the partner never sees it.
func accessLog(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		start := time.Now()
		info := &requestInfo{}
		rec := &statusRecorder{ResponseWriter: w, status: http.StatusOK}
		defer func() {
			if v := recover(); v != nil {
				log.Printf("request %s %s panic: %v", r.Method, r.URL.Path, v)
				rec.status = http.StatusInternalServerError
				writeError(rec, http.StatusInternalServerError, "internal error")
			}
			user := info.userID
			if user == "" {
				user = "-"
			}
			log.Printf("request %s %s status=%d dur=%dms user=%s", r.Method, r.URL.Path, rec.status, time.Since(start).Milliseconds(), user)
		}()
		next.ServeHTTP(rec, r.WithContext(context.WithValue(r.Context(), requestInfoKey{}, info)))
	})
}
