package middleware

import (
	"encoding/json"
	"math"
	"net"
	"net/http"
	"strconv"
	"strings"
	"sync"
	"time"
)

type rateWindow struct {
	startedAt time.Time
	count     int
}

type fixedWindowRateLimiter struct {
	limit       int
	window      time.Duration
	now         func() time.Time
	mu          sync.Mutex
	entries     map[string]rateWindow
	lastCleanup time.Time
}

func newFixedWindowRateLimiter(limit int, window time.Duration) *fixedWindowRateLimiter {
	if limit <= 0 {
		panic("rate limit must be positive")
	}
	if window <= 0 {
		panic("rate limit window must be positive")
	}
	return &fixedWindowRateLimiter{
		limit:   limit,
		window:  window,
		now:     time.Now,
		entries: make(map[string]rateWindow),
	}
}

func (l *fixedWindowRateLimiter) allow(key string) (bool, time.Duration) {
	now := l.now()

	l.mu.Lock()
	defer l.mu.Unlock()

	if l.lastCleanup.IsZero() || now.Sub(l.lastCleanup) >= l.window {
		for existingKey, entry := range l.entries {
			if !now.Before(entry.startedAt.Add(l.window)) {
				delete(l.entries, existingKey)
			}
		}
		l.lastCleanup = now
	}

	entry, ok := l.entries[key]
	if !ok || !now.Before(entry.startedAt.Add(l.window)) {
		l.entries[key] = rateWindow{startedAt: now, count: 1}
		return true, 0
	}
	if entry.count >= l.limit {
		return false, entry.startedAt.Add(l.window).Sub(now)
	}

	entry.count++
	l.entries[key] = entry
	return true, 0
}

func RateLimitMiddleware(limit int, window time.Duration, trustProxyHeaders bool) func(http.Handler) http.Handler {
	limiter := newFixedWindowRateLimiter(limit, window)

	return func(next http.Handler) http.Handler {
		return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
			allowed, retryAfter := limiter.allow(rateLimitKey(r, trustProxyHeaders))
			if allowed {
				next.ServeHTTP(w, r)
				return
			}

			retryAfterSeconds := int(math.Ceil(retryAfter.Seconds()))
			if retryAfterSeconds < 1 {
				retryAfterSeconds = 1
			}
			w.Header().Set("Content-Type", "application/json")
			w.Header().Set("Cache-Control", "no-store")
			w.Header().Set("Retry-After", strconv.Itoa(retryAfterSeconds))
			w.WriteHeader(http.StatusTooManyRequests)
			_ = json.NewEncoder(w).Encode(struct {
				Code    string `json:"code"`
				Message string `json:"message"`
			}{Code: "TOO_MANY_REQUESTS", Message: "Слишком много запросов. Попробуйте позже"})
		})
	}
}

func rateLimitKey(r *http.Request, trustProxyHeaders bool) string {
	if trustProxyHeaders {
		parts := strings.Split(r.Header.Get("X-Forwarded-For"), ",")
		candidate := strings.TrimSpace(parts[len(parts)-1])
		if ip := net.ParseIP(candidate); ip != nil {
			return ip.String()
		}
	}

	if host, _, err := net.SplitHostPort(r.RemoteAddr); err == nil {
		return host
	}
	if ip := net.ParseIP(r.RemoteAddr); ip != nil {
		return ip.String()
	}
	return "unknown"
}
