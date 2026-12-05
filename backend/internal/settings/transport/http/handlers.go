package http

import (
	"encoding/json"
	"errors"
	"io"
	"log/slog"
	"net/http"
	"strconv"

	"chorly/m/internal/middleware"
	"chorly/m/internal/models"
	"chorly/m/internal/settings"
	"chorly/m/internal/settings/service"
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

func (h *Handler) GetSettings(w http.ResponseWriter, r *http.Request) {
	familyGroupID, userID, ok := h.familyRequest(w, r)
	if !ok {
		return
	}

	result, err := h.service.GetSettings(r.Context(), userID, familyGroupID)
	if h.writeServiceError(w, r, err, "load family settings failed") {
		return
	}
	h.writeJSON(w, r, settingsResponseFromModel(result))
}

func (h *Handler) UpdateSettings(w http.ResponseWriter, r *http.Request) {
	familyGroupID, userID, ok := h.familyRequest(w, r)
	if !ok {
		return
	}

	var request struct {
		RequireApproval *bool `json:"requireApproval"`
	}
	if err := decodeJSON(w, r, &request); err != nil {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	result, err := h.service.UpdateSettings(r.Context(), userID, familyGroupID, request.RequireApproval)
	if h.writeServiceError(w, r, err, "update family settings failed") {
		return
	}
	h.writeJSON(w, r, settingsResponseFromModel(result))
}

type settingsResponse struct {
	FamilyGroupID   int64 `json:"familyGroupId"`
	RequireApproval bool  `json:"requireApproval"`
}

func settingsResponseFromModel(result *models.FamilySettings) settingsResponse {
	return settingsResponse{
		FamilyGroupID:   result.FamilyGroupID,
		RequireApproval: result.RequireApproval,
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
	case errors.Is(err, settings.ErrInvalidInput):
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректные данные запроса")
	case errors.Is(err, settings.ErrNotFamilyMember), errors.Is(err, settings.ErrForbidden):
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

func decodeJSON(w http.ResponseWriter, r *http.Request, destination any) error {
	r.Body = http.MaxBytesReader(w, r.Body, 1<<20)
	decoder := json.NewDecoder(r.Body)
	decoder.DisallowUnknownFields()
	if err := decoder.Decode(destination); err != nil {
		return err
	}

	var extra any
	if err := decoder.Decode(&extra); !errors.Is(err, io.EOF) {
		if err == nil {
			return errors.New("request body must contain a single JSON value")
		}
		return err
	}
	return nil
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
