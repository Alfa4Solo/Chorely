package http

import (
	"context"
	"encoding/json"
	"errors"
	"io"
	"log/slog"
	"net/http"
	"strconv"
	"strings"
	"time"

	"chorly/m/internal/middleware"
	"chorly/m/internal/models"
	"chorly/m/internal/wish"
	"chorly/m/internal/wish/service"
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

func (h *Handler) CreateWish(w http.ResponseWriter, r *http.Request) {
	var request struct {
		FamilyGroupID int64   `json:"familyGroupId"`
		Title         string  `json:"title"`
		Description   *string `json:"description"`
		Price         *int    `json:"price"`
	}
	if err := decodeJSON(w, r, &request); err != nil || request.FamilyGroupID <= 0 || strings.TrimSpace(request.Title) == "" || request.Price == nil {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	created, err := h.service.CreateWish(r.Context(), userID, request.FamilyGroupID, request.Title, request.Description, *request.Price)
	if h.writeServiceError(w, r, err, "create wish failed") {
		return
	}

	w.WriteHeader(http.StatusCreated)
	h.writeJSON(w, r, wishResponseFromModel(created))
}

func (h *Handler) ListWishes(w http.ResponseWriter, r *http.Request) {
	familyGroupID, err := strconv.ParseInt(r.URL.Query().Get("family_id"), 10, 64)
	if err != nil || familyGroupID <= 0 {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Укажите корректный family_id")
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	wishes, err := h.service.ListWishes(r.Context(), userID, familyGroupID)
	if h.writeServiceError(w, r, err, "list wishes failed") {
		return
	}

	response := make([]wishResponse, 0, len(wishes))
	for i := range wishes {
		response = append(response, wishResponseFromModel(&wishes[i]))
	}
	h.writeJSON(w, r, response)
}

func (h *Handler) UpdateWish(w http.ResponseWriter, r *http.Request) {
	wishID, err := strconv.ParseInt(r.PathValue("wishId"), 10, 64)
	if err != nil || wishID <= 0 {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректный параметр пути")
		return
	}

	var request struct {
		Title       optionalString `json:"title"`
		Description optionalString `json:"description"`
		Price       optionalInt    `json:"price"`
	}
	if err := decodeJSON(w, r, &request); err != nil {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	input := wish.UpdateInput{}
	if request.Title.Set {
		if request.Title.Value == nil {
			h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Название желания не может быть null")
			return
		}
		input.Title = request.Title.Value
	}
	if request.Description.Set {
		input.UpdateDescription = true
		input.Description = request.Description.Value
	}
	if request.Price.Set {
		if request.Price.Value == nil {
			h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Цена не может быть null")
			return
		}
		input.Price = request.Price.Value
	}

	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	updated, err := h.service.UpdateWish(r.Context(), userID, wishID, input)
	if h.writeServiceError(w, r, err, "update wish failed") {
		return
	}
	h.writeJSON(w, r, wishResponseFromModel(updated))
}

func (h *Handler) DeleteWish(w http.ResponseWriter, r *http.Request) {
	wishID, err := strconv.ParseInt(r.PathValue("wishId"), 10, 64)
	if err != nil || wishID <= 0 {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректный параметр пути")
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	if err := h.service.DeleteWish(r.Context(), userID, wishID); h.writeServiceError(w, r, err, "delete wish failed") {
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *Handler) ApproveWish(w http.ResponseWriter, r *http.Request) {
	h.wishAction(w, r, h.service.ApproveWish, "approve wish failed")
}

func (h *Handler) RejectWish(w http.ResponseWriter, r *http.Request) {
	h.wishAction(w, r, h.service.RejectWish, "reject wish failed")
}

func (h *Handler) BuyWish(w http.ResponseWriter, r *http.Request) {
	h.wishAction(w, r, h.service.BuyWish, "buy wish failed")
}

func (h *Handler) FulfillWish(w http.ResponseWriter, r *http.Request) {
	h.wishAction(w, r, h.service.FulfillWish, "fulfill wish failed")
}

func (h *Handler) wishAction(w http.ResponseWriter, r *http.Request, action func(ctx context.Context, userID, wishID int64) (*models.Wish, error), message string) {
	wishID, err := strconv.ParseInt(r.PathValue("wishId"), 10, 64)
	if err != nil || wishID <= 0 {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректный параметр пути")
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	updated, err := action(r.Context(), userID, wishID)
	if h.writeServiceError(w, r, err, message) {
		return
	}
	h.writeJSON(w, r, wishResponseFromModel(updated))
}

type wishResponse struct {
	WishID        int64      `json:"wishId"`
	FamilyGroupID int64      `json:"familyGroupId"`
	CreatedBy     int64      `json:"createdBy"`
	Title         string     `json:"title"`
	Description   *string    `json:"description"`
	Price         int        `json:"price"`
	Status        string     `json:"status"`
	ApprovedBy    *int64     `json:"approvedBy"`
	CreatedAt     time.Time  `json:"createdAt"`
	PurchasedAt   *time.Time `json:"purchasedAt"`
	FulfilledAt   *time.Time `json:"fulfilledAt"`
}

func wishResponseFromModel(item *models.Wish) wishResponse {
	// Older Android builds require a number. Zero does not identify a user.
	var createdBy int64
	if item.CreatedBy != nil {
		createdBy = *item.CreatedBy
	}
	return wishResponse{
		WishID:        item.ID,
		FamilyGroupID: item.FamilyGroupID,
		CreatedBy:     createdBy,
		Title:         item.Title,
		Description:   item.Description,
		Price:         item.Price,
		Status:        item.Status,
		ApprovedBy:    item.ApprovedBy,
		CreatedAt:     item.CreatedAt,
		PurchasedAt:   item.PurchasedAt,
		FulfilledAt:   item.FulfilledAt,
	}
}

func (h *Handler) authenticatedUserID(w http.ResponseWriter, r *http.Request) (int64, bool) {
	userID, ok := middleware.UserID(r.Context())
	if !ok {
		h.writeError(w, r, http.StatusUnauthorized, "UNAUTHORIZED", "Требуется авторизация")
	}
	return userID, ok
}

func (h *Handler) writeServiceError(w http.ResponseWriter, r *http.Request, err error, message string) bool {
	if err == nil {
		return false
	}

	switch {
	case errors.Is(err, wish.ErrInvalidInput):
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректные данные запроса")
	case errors.Is(err, wish.ErrWishNotFound):
		h.writeError(w, r, http.StatusNotFound, "WISH_NOT_FOUND", "Желание не найдено")
	case errors.Is(err, wish.ErrNotFamilyMember), errors.Is(err, wish.ErrForbidden):
		h.writeError(w, r, http.StatusForbidden, "FORBIDDEN", "Недостаточно прав")
	case errors.Is(err, wish.ErrInvalidTransition):
		h.writeError(w, r, http.StatusConflict, "INVALID_WISH_TRANSITION", "Недопустимый переход состояния желания")
	case errors.Is(err, wish.ErrInsufficientPoints):
		h.writeError(w, r, http.StatusConflict, "INSUFFICIENT_POINTS", "Недостаточно очков")
	default:
		h.logger.ErrorContext(r.Context(), message,
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
		h.writeError(w, r, http.StatusInternalServerError, "INTERNAL_ERROR", "Внутренняя ошибка сервера")
	}
	return true
}

type optionalString struct {
	Set   bool
	Value *string
}

func (o *optionalString) UnmarshalJSON(data []byte) error {
	o.Set = true
	return json.Unmarshal(data, &o.Value)
}

type optionalInt struct {
	Set   bool
	Value *int
}

func (o *optionalInt) UnmarshalJSON(data []byte) error {
	o.Set = true
	return json.Unmarshal(data, &o.Value)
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
