package http

import "net/http"

// MapWishRoutes регистрирует маршруты фичи wish и её middleware.
func MapWishRoutes(mux *http.ServeMux, handler *Handler, requireAuth func(http.Handler) http.Handler) {
	wishMux := http.NewServeMux()
	wishMux.HandleFunc("PATCH /{wishId}", handler.UpdateWish)
	wishMux.HandleFunc("DELETE /{wishId}", handler.DeleteWish)
	wishMux.HandleFunc("PATCH /{wishId}/approve", handler.ApproveWish)
	wishMux.HandleFunc("PATCH /{wishId}/reject", handler.RejectWish)
	wishMux.HandleFunc("POST /{wishId}/buy", handler.BuyWish)
	wishMux.HandleFunc("PATCH /{wishId}/fulfill", handler.FulfillWish)

	mux.Handle("/api/wishes", requireAuth(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		switch r.Method {
		case http.MethodGet:
			handler.ListWishes(w, r)
		case http.MethodPost:
			handler.CreateWish(w, r)
		default:
			w.Header().Set("Allow", "GET, POST")
			w.WriteHeader(http.StatusMethodNotAllowed)
		}
	})))
	mux.Handle("/api/wishes/", requireAuth(http.StripPrefix("/api/wishes", wishMux)))
}
