package http

import (
	"net/http"
)

// MapAuthRoutes регистрирует маршруты фичи auth.
// requireAuth — middleware проверки JWT, собирается в composition root.
func MapAuthRoutes(mux *http.ServeMux, handler *Handler, requireAuth func(http.Handler) http.Handler) {
	authMux := http.NewServeMux()
	authMux.HandleFunc("POST /magic-link", handler.MagicLink)
	authMux.HandleFunc("POST /verify", handler.Verify)
	authMux.Handle("GET /me", requireAuth(http.HandlerFunc(handler.Me)))

	mux.Handle("/api/auth/", http.StripPrefix("/api/auth", authMux))
}
