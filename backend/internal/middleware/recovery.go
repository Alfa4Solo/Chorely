package middleware

import (
	"encoding/json"
	"log/slog"
	"net/http"
	"runtime/debug"
)

func RecoveryMiddleware(logger *slog.Logger) func(http.Handler) http.Handler {
	if logger == nil {
		logger = slog.Default()
	}

	return func(next http.Handler) http.Handler {
		return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
			recorder := &statusRecorder{ResponseWriter: w}
			defer func() {
				if recovered := recover(); recovered != nil {
					logger.ErrorContext(r.Context(), "http request recovered",
						"request_id", RequestID(r.Context()),
						"panic", recovered,
						"stack", string(debug.Stack()),
					)
					if recorder.statusCode != 0 {
						return
					}

					recorder.Header().Del("Content-Length")
					recorder.Header().Set("Content-Type", "application/json")
					recorder.Header().Set("Cache-Control", "no-store")
					recorder.WriteHeader(http.StatusInternalServerError)
					_ = json.NewEncoder(recorder).Encode(struct {
						Code    string `json:"code"`
						Message string `json:"message"`
					}{Code: "INTERNAL_ERROR", Message: "Внутренняя ошибка сервера"})
				}
			}()

			next.ServeHTTP(recorder, r)
		})
	}
}
