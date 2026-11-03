package middleware

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"log/slog"
	"net/http"
	"runtime/debug"
	"strings"
	"time"
)

const RequestIDHeader = "X-Request-ID"

type requestIDContextKey struct{}

func RequestID(ctx context.Context) string {
	requestID, _ := ctx.Value(requestIDContextKey{}).(string)
	return requestID
}

func LoggingMiddleware(logger *slog.Logger) func(http.Handler) http.Handler {
	if logger == nil {
		logger = slog.Default()
	}

	return func(next http.Handler) http.Handler {
		return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
			requestID, err := newRequestID(r.Header.Get(RequestIDHeader))
			if err != nil {
				logger.ErrorContext(r.Context(), "request id generation failed", "error", err)
				w.WriteHeader(http.StatusInternalServerError)
				return
			}

			w.Header().Set(RequestIDHeader, requestID)
			ctx := context.WithValue(r.Context(), requestIDContextKey{}, requestID)
			r = r.WithContext(ctx)

			start := time.Now()
			recorder := &statusRecorder{ResponseWriter: w}
			var panicValue any

			defer func() {
				if recovered := recover(); recovered != nil {
					panicValue = recovered
				}

				status := recorder.statusCode
				if status == 0 {
					status = http.StatusOK
					if panicValue != nil {
						status = http.StatusInternalServerError
					}
				}

				args := []any{
					"request_id", requestID,
					"method", r.Method,
					"path", r.URL.EscapedPath(),
					"status", status,
					"duration", time.Since(start),
				}

				if panicValue != nil {
					logger.ErrorContext(r.Context(), "http request panicked", append(args,
						"panic", panicValue,
						"stack", string(debug.Stack()),
					)...)
					panic(panicValue)
				}

				switch {
				case status >= http.StatusInternalServerError:
					logger.ErrorContext(r.Context(), "http request", args...)
				case status >= http.StatusBadRequest:
					logger.WarnContext(r.Context(), "http request", args...)
				default:
					logger.InfoContext(r.Context(), "http request", args...)
				}
			}()

			next.ServeHTTP(recorder, r)
		})
	}
}

func newRequestID(incoming string) (string, error) {
	if validRequestID(incoming) {
		return incoming, nil
	}

	var id [16]byte
	if _, err := rand.Read(id[:]); err != nil {
		return "", err
	}

	return hex.EncodeToString(id[:]), nil
}

func validRequestID(id string) bool {
	if len(id) == 0 || len(id) > 128 {
		return false
	}

	for _, char := range id {
		if !(char >= 'a' && char <= 'z') &&
			!(char >= 'A' && char <= 'Z') &&
			!(char >= '0' && char <= '9') &&
			!strings.ContainsRune("-_.", char) {
			return false
		}
	}

	return true
}

type statusRecorder struct {
	http.ResponseWriter
	statusCode int
}

func (r *statusRecorder) WriteHeader(statusCode int) {
	if r.statusCode != 0 {
		return
	}

	if statusCode < 100 || statusCode >= 200 || statusCode == http.StatusSwitchingProtocols {
		r.statusCode = statusCode
	}
	r.ResponseWriter.WriteHeader(statusCode)
}

func (r *statusRecorder) Write(b []byte) (int, error) {
	if r.statusCode == 0 {
		r.statusCode = http.StatusOK
	}
	return r.ResponseWriter.Write(b)
}

func (r *statusRecorder) Unwrap() http.ResponseWriter {
	return r.ResponseWriter
}
