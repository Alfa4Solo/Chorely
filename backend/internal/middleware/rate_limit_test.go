package middleware

import (
	"net/http"
	"net/http/httptest"
	"strconv"
	"testing"
	"time"
)

func TestRateLimitMiddleware(t *testing.T) {
	handler := RateLimitMiddleware(2, time.Minute, false)(http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		w.WriteHeader(http.StatusNoContent)
	}))

	for i := 0; i < 2; i++ {
		recorder := httptest.NewRecorder()
		handler.ServeHTTP(recorder, httptest.NewRequest(http.MethodPost, "/", nil))
		if recorder.Code != http.StatusNoContent {
			t.Fatalf("request %d: expected status %d, got %d", i+1, http.StatusNoContent, recorder.Code)
		}
	}

	recorder := httptest.NewRecorder()
	handler.ServeHTTP(recorder, httptest.NewRequest(http.MethodPost, "/", nil))
	if recorder.Code != http.StatusTooManyRequests {
		t.Fatalf("expected status %d, got %d", http.StatusTooManyRequests, recorder.Code)
	}
	retryAfter, err := strconv.Atoi(recorder.Header().Get("Retry-After"))
	if err != nil || retryAfter < 1 || retryAfter > 60 {
		t.Fatalf("unexpected Retry-After value %q", recorder.Header().Get("Retry-After"))
	}
}

func TestRateLimitMiddlewareSeparatesClients(t *testing.T) {
	handler := RateLimitMiddleware(1, time.Minute, false)(http.HandlerFunc(func(w http.ResponseWriter, _ *http.Request) {
		w.WriteHeader(http.StatusNoContent)
	}))

	first := httptest.NewRequest(http.MethodPost, "/", nil)
	first.RemoteAddr = "192.0.2.1:1000"
	second := httptest.NewRequest(http.MethodPost, "/", nil)
	second.RemoteAddr = "192.0.2.2:1000"

	for _, request := range []*http.Request{first, second} {
		recorder := httptest.NewRecorder()
		handler.ServeHTTP(recorder, request)
		if recorder.Code != http.StatusNoContent {
			t.Fatalf("expected status %d for %s, got %d", http.StatusNoContent, request.RemoteAddr, recorder.Code)
		}
	}
}

func TestFixedWindowRateLimiterResetsWindow(t *testing.T) {
	now := time.Date(2026, time.November, 3, 12, 0, 0, 0, time.UTC)
	limiter := newFixedWindowRateLimiter(1, time.Minute)
	limiter.now = func() time.Time { return now }

	if allowed, _ := limiter.allow("client"); !allowed {
		t.Fatal("expected first request to be allowed")
	}
	if allowed, retryAfter := limiter.allow("client"); allowed || retryAfter != time.Minute {
		t.Fatalf("expected blocked request with one-minute retry, got allowed=%v retry=%v", allowed, retryAfter)
	}

	now = now.Add(time.Minute)
	if allowed, _ := limiter.allow("client"); !allowed {
		t.Fatal("expected request after window reset to be allowed")
	}
}

func TestRateLimitKeyUsesLastForwardedAddress(t *testing.T) {
	request := httptest.NewRequest(http.MethodPost, "/", nil)
	request.Header.Set("X-Forwarded-For", "198.51.100.10, 203.0.113.20")

	if got := rateLimitKey(request, true); got != "203.0.113.20" {
		t.Fatalf("expected last forwarded address, got %q", got)
	}
	if got := rateLimitKey(request, false); got != "192.0.2.1" {
		t.Fatalf("expected remote address when proxy headers are not trusted, got %q", got)
	}
}
