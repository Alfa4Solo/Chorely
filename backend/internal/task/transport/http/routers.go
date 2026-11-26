package http

import "net/http"

// MapTaskRoutes регистрирует маршруты фичи task и её middleware.
func MapTaskRoutes(mux *http.ServeMux, handler *Handler, requireAuth func(http.Handler) http.Handler) {
	taskMux := http.NewServeMux()
	taskMux.HandleFunc("GET /{taskId}", handler.GetTask)
	taskMux.HandleFunc("PATCH /{taskId}", handler.UpdateTask)
	taskMux.HandleFunc("DELETE /{taskId}", handler.DeleteTask)
	taskMux.HandleFunc("PATCH /{taskId}/do", handler.DoTask)
	taskMux.HandleFunc("PATCH /{taskId}/complete", handler.CompleteTask)
	taskMux.HandleFunc("PATCH /{taskId}/approve", handler.ApproveTask)
	taskMux.HandleFunc("PATCH /{taskId}/reject", handler.RejectTask)

	mux.Handle("/api/tasks", requireAuth(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		switch r.Method {
		case http.MethodGet:
			handler.ListTasks(w, r)
		case http.MethodPost:
			handler.CreateTask(w, r)
		default:
			w.Header().Set("Allow", "GET, POST")
			w.WriteHeader(http.StatusMethodNotAllowed)
		}
	})))
	mux.Handle("/api/tasks/", requireAuth(http.StripPrefix("/api/tasks", taskMux)))
}
