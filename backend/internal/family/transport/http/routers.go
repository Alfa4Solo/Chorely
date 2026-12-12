package http

import (
	"net/http"
	"strings"
	"time"

	"chorly/m/internal/middleware"
)

type Subroutes struct {
	Rating        http.HandlerFunc
	History       http.HandlerFunc
	SettingsGet   http.HandlerFunc
	SettingsPatch http.HandlerFunc
}

// MapFamilyRoutes регистрирует маршруты фичи family и её middleware.
func MapFamilyRoutes(mux *http.ServeMux, handler *Handler, requireAuth func(http.Handler) http.Handler, trustProxyHeaders bool, subroutes Subroutes) {
	familyMux := http.NewServeMux()
	joinLimiter := middleware.RateLimitMiddleware(20, 15*time.Minute, trustProxyHeaders)

	familyMux.Handle("GET /", http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		handler.routeGet(w, r, joinLimiter(http.HandlerFunc(handler.GetJoinPreview)), subroutes)
	}))
	familyMux.Handle("/", methodHandler(http.MethodPost, http.HandlerFunc(handler.CreateFamily)))
	familyMux.Handle("POST /join", joinLimiter(http.HandlerFunc(handler.JoinFamily)))
	familyMux.HandleFunc("PATCH /{familyGroupId}", handler.RenameFamily)
	familyMux.HandleFunc("PATCH /{familyGroupId}/members/{userId}/role", handler.UpdateMemberRole)
	familyMux.HandleFunc("PATCH /{familyGroupId}/members/{userId}/role-name", handler.UpdateMemberRoleName)
	familyMux.HandleFunc("DELETE /{familyGroupId}/members/me", handler.LeaveFamily)
	familyMux.HandleFunc("DELETE /{familyGroupId}", handler.DeleteFamily)
	if subroutes.SettingsPatch != nil {
		familyMux.HandleFunc("PATCH /{familyGroupId}/settings", subroutes.SettingsPatch)
	}

	mux.Handle("/api/families", requireAuth(methodHandler(http.MethodPost, http.HandlerFunc(handler.CreateFamily))))
	mux.Handle("/api/families/", requireAuth(http.StripPrefix("/api/families", familyMux)))
}

func (h *Handler) routeGet(w http.ResponseWriter, r *http.Request, joinPreview http.Handler, subroutes Subroutes) {
	path := strings.Trim(r.URL.Path, "/")
	if path == "" {
		h.writeError(w, r, http.StatusNotFound, "NOT_FOUND", "Маршрут не найден")
		return
	}

	segments := strings.Split(path, "/")
	switch {
	case len(segments) == 2 && segments[0] == "join":
		r.SetPathValue("code", segments[1])
		joinPreview.ServeHTTP(w, r)
	case len(segments) == 1:
		r.SetPathValue("familyGroupId", segments[0])
		h.GetFamily(w, r)
	case len(segments) == 2 && segments[1] == "members":
		r.SetPathValue("familyGroupId", segments[0])
		h.ListMembers(w, r)
	case len(segments) == 2 && segments[1] == "rating" && subroutes.Rating != nil:
		r.SetPathValue("familyGroupId", segments[0])
		subroutes.Rating(w, r)
	case len(segments) == 2 && segments[1] == "history" && subroutes.History != nil:
		r.SetPathValue("familyGroupId", segments[0])
		subroutes.History(w, r)
	case len(segments) == 2 && segments[1] == "settings" && subroutes.SettingsGet != nil:
		r.SetPathValue("familyGroupId", segments[0])
		subroutes.SettingsGet(w, r)
	default:
		h.writeError(w, r, http.StatusNotFound, "NOT_FOUND", "Маршрут не найден")
	}
}

func methodHandler(method string, next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Method != method {
			w.Header().Set("Allow", method)
			w.WriteHeader(http.StatusMethodNotAllowed)
			return
		}
		next.ServeHTTP(w, r)
	})
}
