package http

import (
	"net/http"
	"time"

	"chorly/m/internal/middleware"
)

// MapAuthRoutes регистрирует маршруты фичи auth и их middleware.
func MapAuthRoutes(mux *http.ServeMux, handler *Handler, requireAuth func(http.Handler) http.Handler, trustProxyHeaders bool) {
	authMux := http.NewServeMux()
	authMux.Handle("POST /magic-link", middleware.RateLimitMiddleware(5, 15*time.Minute, trustProxyHeaders)(http.HandlerFunc(handler.MagicLink)))
	// GET /verify — статичная страница подтверждения; токен не гасится, rate limit не нужен.
	authMux.HandleFunc("GET /verify", handler.VerifyPage)
	authMux.Handle("POST /verify", middleware.RateLimitMiddleware(20, 15*time.Minute, trustProxyHeaders)(http.HandlerFunc(handler.Verify)))
	authMux.Handle("POST /refresh", middleware.RateLimitMiddleware(30, 15*time.Minute, trustProxyHeaders)(http.HandlerFunc(handler.Refresh)))
	authMux.Handle("POST /logout", middleware.RateLimitMiddleware(30, 15*time.Minute, trustProxyHeaders)(http.HandlerFunc(handler.Logout)))
	authMux.Handle("GET /me", requireAuth(http.HandlerFunc(handler.Me)))
	authMux.Handle("PATCH /me", requireAuth(http.HandlerFunc(handler.PatchProfile)))
	authMux.Handle("DELETE /me", requireAuth(http.HandlerFunc(handler.DeleteMe)))

	mux.Handle("/api/auth/", http.StripPrefix("/api/auth", authMux))
}
