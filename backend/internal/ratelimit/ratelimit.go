// Package ratelimit provides a per-client-IP rate limit for the handlers
// that accept a link code or a recovery key, so a 6-character code or a
// recovery key cannot be guessed by repeated tries (engineering standard).
package ratelimit

import (
	"net"
	"net/http"
	"sync"

	"golang.org/x/time/rate"
)

// Limiter rate limits requests per client IP.
type Limiter struct {
	rps   rate.Limit
	burst int

	mu       sync.Mutex
	visitors map[string]*rate.Limiter
}

// New returns a Limiter allowing rps requests per second per IP, with burst
// allowed immediately.
func New(rps rate.Limit, burst int) *Limiter {
	return &Limiter{rps: rps, burst: burst, visitors: make(map[string]*rate.Limiter)}
}

// Middleware wraps next, rejecting with 429 once an IP exceeds its limit.
func (l *Limiter) Middleware(next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if !l.allow(clientIP(r)) {
			http.Error(w, "too many requests", http.StatusTooManyRequests)
			return
		}
		next.ServeHTTP(w, r)
	})
}

func (l *Limiter) allow(ip string) bool {
	l.mu.Lock()
	v, ok := l.visitors[ip]
	if !ok {
		v = rate.NewLimiter(l.rps, l.burst)
		l.visitors[ip] = v
	}
	l.mu.Unlock()
	return v.Allow()
}

func clientIP(r *http.Request) string {
	host, _, err := net.SplitHostPort(r.RemoteAddr)
	if err != nil {
		return r.RemoteAddr
	}
	return host
}
