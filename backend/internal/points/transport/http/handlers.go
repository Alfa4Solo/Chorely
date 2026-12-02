package http

import (
	"encoding/json"
	"errors"
	"log/slog"
	"net/http"
	"strconv"
	"time"

	"chorly/m/internal/middleware"
	"chorly/m/internal/models"
	"chorly/m/internal/points"
	"chorly/m/internal/points/service"
)

type Handler struct {
	service *service.Service
	logger  *slog.Logger
}

func NewHandler(service *service.Service, logger *slog.Logger) *Handler {
	if logger == nil {
		logger = slog.Default()
	}
	return &Handler{service: service, logger: logger}
}

func (h *Handler) GetBank(w http.ResponseWriter, r *http.Request) {
	familyGroupID, userID, ok := h.familyRequest(w, r)
	if !ok {
		return
	}

	bank, err := h.service.GetBank(r.Context(), userID, familyGroupID)
	if h.writeServiceError(w, r, err, "load family bank failed") {
		return
	}
	h.writeJSON(w, r, bankResponse{
		FamilyGroupID: bank.FamilyGroupID,
		Balance:       bank.Balance,
	})
}

func (h *Handler) GetRating(w http.ResponseWriter, r *http.Request) {
	familyGroupID, userID, ok := h.familyRequest(w, r)
	if !ok {
		return
	}

	entries, err := h.service.GetRating(r.Context(), userID, familyGroupID)
	if h.writeServiceError(w, r, err, "load family rating failed") {
		return
	}

	response := make([]ratingEntryResponse, 0, len(entries))
	for _, entry := range entries {
		response = append(response, ratingEntryFromModel(entry))
	}
	h.writeJSON(w, r, response)
}

func (h *Handler) GetHistory(w http.ResponseWriter, r *http.Request) {
	familyGroupID, userID, ok := h.familyRequest(w, r)
	if !ok {
		return
	}

	entries, err := h.service.GetHistory(r.Context(), userID, familyGroupID)
	if h.writeServiceError(w, r, err, "load task history failed") {
		return
	}

	response := make([]historyEntryResponse, 0, len(entries))
	for _, entry := range entries {
		response = append(response, historyEntryFromModel(entry))
	}
	h.writeJSON(w, r, response)
}

type bankResponse struct {
	FamilyGroupID int64 `json:"familyGroupId"`
	Balance       int   `json:"balance"`
}

type ratingEntryResponse struct {
	UserID          int64   `json:"userId"`
	Name            string  `json:"name"`
	RoleDisplayName *string `json:"roleDisplayName"`
	Points          int     `json:"points"`
	Rank            int     `json:"rank"`
}

type historyEntryResponse struct {
	TaskID      int64     `json:"taskId"`
	Name        string    `json:"name"`
	AssigneeID  *int64    `json:"assigneeId"`
	Points      int       `json:"points"`
	CompletedAt time.Time `json:"completedAt"`
}

func ratingEntryFromModel(entry models.RatingEntry) ratingEntryResponse {
	return ratingEntryResponse{
		UserID:          entry.UserID,
		Name:            entry.Name,
		RoleDisplayName: entry.RoleDisplayName,
		Points:          entry.Points,
		Rank:            entry.Rank,
	}
}

func historyEntryFromModel(entry models.TaskHistoryEntry) historyEntryResponse {
	return historyEntryResponse{
		TaskID:      entry.TaskID,
		Name:        entry.Name,
		AssigneeID:  entry.AssigneeID,
		Points:      entry.Points,
		CompletedAt: entry.CompletedAt,
	}
}

func (h *Handler) familyRequest(w http.ResponseWriter, r *http.Request) (int64, int64, bool) {
	familyGroupID, err := strconv.ParseInt(r.PathValue("familyGroupId"), 10, 64)
	if err != nil || familyGroupID <= 0 {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректный параметр пути")
		return 0, 0, false
	}
	userID, ok := middleware.UserID(r.Context())
	if !ok {
		h.writeError(w, r, http.StatusUnauthorized, "UNAUTHORIZED", "Требуется авторизация")
		return 0, 0, false
	}
	return familyGroupID, userID, true
}

func (h *Handler) writeServiceError(w http.ResponseWriter, r *http.Request, err error, message string) bool {
	if err == nil {
		return false
	}

	switch {
	case errors.Is(err, points.ErrInvalidInput):
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректные данные запроса")
	case errors.Is(err, points.ErrNotFamilyMember):
		h.writeError(w, r, http.StatusForbidden, "FORBIDDEN", "Недостаточно прав")
	default:
		h.logger.ErrorContext(r.Context(), message,
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
		h.writeError(w, r, http.StatusInternalServerError, "INTERNAL_ERROR", "Внутренняя ошибка сервера")
	}
	return true
}

func (h *Handler) writeJSON(w http.ResponseWriter, r *http.Request, payload any) {
	w.Header().Set("Content-Type", "application/json")
	if err := json.NewEncoder(w).Encode(payload); err != nil {
		h.logger.ErrorContext(r.Context(), "write response failed",
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
	}
}

func (h *Handler) writeError(w http.ResponseWriter, r *http.Request, status int, code, message string) {
	w.Header().Set("Content-Type", "application/json")
	w.Header().Set("Cache-Control", "no-store")
	w.WriteHeader(status)
	if err := json.NewEncoder(w).Encode(struct {
		Code    string `json:"code"`
		Message string `json:"message"`
	}{Code: code, Message: message}); err != nil {
		h.logger.ErrorContext(r.Context(), "write error response failed",
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
	}
}
