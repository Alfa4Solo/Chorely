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
	"chorly/m/internal/task"
	"chorly/m/internal/task/service"
)

const dateLayout = "2006-01-02"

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

func (h *Handler) CreateTask(w http.ResponseWriter, r *http.Request) {
	var request struct {
		FamilyGroupID int64   `json:"familyGroupId"`
		AssigneeID    *int64  `json:"assigneeId"`
		Name          string  `json:"name"`
		Description   *string `json:"description"`
		Points        *int    `json:"points"`
		DueAt         *string `json:"dueAt"`
	}
	if err := decodeJSON(w, r, &request); err != nil || request.FamilyGroupID <= 0 || strings.TrimSpace(request.Name) == "" || request.Points == nil {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}
	dueAt, ok := h.parseOptionalDate(w, r, request.DueAt)
	if !ok {
		return
	}

	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	created, err := h.service.CreateTask(r.Context(), userID, task.CreateInput{
		FamilyGroupID: request.FamilyGroupID,
		AssigneeID:    request.AssigneeID,
		Name:          request.Name,
		Description:   request.Description,
		Points:        *request.Points,
		DueAt:         dueAt,
	})
	if h.writeServiceError(w, r, err, "create task failed") {
		return
	}

	w.WriteHeader(http.StatusCreated)
	h.writeJSON(w, r, taskResponseFromModel(created))
}

func (h *Handler) ListTasks(w http.ResponseWriter, r *http.Request) {
	familyGroupID, err := strconv.ParseInt(r.URL.Query().Get("family_id"), 10, 64)
	if err != nil || familyGroupID <= 0 {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Укажите корректный family_id")
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	tasks, err := h.service.ListTasks(r.Context(), userID, familyGroupID)
	if h.writeServiceError(w, r, err, "list tasks failed") {
		return
	}

	response := make([]taskResponse, 0, len(tasks))
	for i := range tasks {
		response = append(response, taskResponseFromModel(&tasks[i]))
	}
	h.writeJSON(w, r, response)
}

func (h *Handler) GetTask(w http.ResponseWriter, r *http.Request) {
	taskID, ok := h.pathInt64(w, r, "taskId")
	if !ok {
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	item, err := h.service.GetTask(r.Context(), userID, taskID)
	if h.writeServiceError(w, r, err, "load task failed") {
		return
	}
	h.writeJSON(w, r, taskResponseFromModel(item))
}

func (h *Handler) UpdateTask(w http.ResponseWriter, r *http.Request) {
	taskID, ok := h.pathInt64(w, r, "taskId")
	if !ok {
		return
	}

	var request struct {
		Name        optionalString `json:"name"`
		Description optionalString `json:"description"`
		AssigneeID  optionalInt64  `json:"assigneeId"`
		Points      optionalInt    `json:"points"`
		DueAt       optionalString `json:"dueAt"`
	}
	if err := decodeJSON(w, r, &request); err != nil {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	input := task.UpdateInput{}
	if request.Name.Set {
		if request.Name.Value == nil {
			h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Название задачи не может быть null")
			return
		}
		input.Name = request.Name.Value
	}
	if request.Description.Set {
		input.UpdateDescription = true
		input.Description = request.Description.Value
	}
	if request.AssigneeID.Set {
		input.UpdateAssignee = true
		input.AssigneeID = request.AssigneeID.Value
	}
	if request.Points.Set {
		if request.Points.Value == nil {
			h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Очки не могут быть null")
			return
		}
		input.Points = request.Points.Value
	}
	if request.DueAt.Set {
		input.UpdateDueAt = true
		if request.DueAt.Value != nil {
			dueAt, err := time.Parse(dateLayout, *request.DueAt.Value)
			if err != nil {
				h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "dueAt должен быть в формате YYYY-MM-DD")
				return
			}
			input.DueAt = &dueAt
		}
	}

	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	updated, err := h.service.UpdateTask(r.Context(), userID, taskID, input)
	if h.writeServiceError(w, r, err, "update task failed") {
		return
	}
	h.writeJSON(w, r, taskResponseFromModel(updated))
}

func (h *Handler) DeleteTask(w http.ResponseWriter, r *http.Request) {
	taskID, ok := h.pathInt64(w, r, "taskId")
	if !ok {
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	if err := h.service.DeleteTask(r.Context(), userID, taskID); h.writeServiceError(w, r, err, "delete task failed") {
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *Handler) DoTask(w http.ResponseWriter, r *http.Request) {
	h.taskAction(w, r, h.service.DoTask, "do task failed")
}

func (h *Handler) CompleteTask(w http.ResponseWriter, r *http.Request) {
	h.taskAction(w, r, h.service.CompleteTask, "complete task failed")
}

func (h *Handler) ApproveTask(w http.ResponseWriter, r *http.Request) {
	h.taskAction(w, r, h.service.ApproveTask, "approve task failed")
}

func (h *Handler) RejectTask(w http.ResponseWriter, r *http.Request) {
	h.taskAction(w, r, h.service.RejectTask, "reject task failed")
}

func (h *Handler) taskAction(w http.ResponseWriter, r *http.Request, action func(ctx context.Context, userID, taskID int64) (*models.Task, error), message string) {
	taskID, ok := h.pathInt64(w, r, "taskId")
	if !ok {
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	updated, err := action(r.Context(), userID, taskID)
	if h.writeServiceError(w, r, err, message) {
		return
	}
	h.writeJSON(w, r, taskResponseFromModel(updated))
}

type taskResponse struct {
	TaskID        int64     `json:"taskId"`
	FamilyGroupID int64     `json:"familyGroupId"`
	CreatorID     int64     `json:"creatorId"`
	AssigneeID    *int64    `json:"assigneeId"`
	Name          string    `json:"name"`
	Description   *string   `json:"description"`
	Status        string    `json:"status"`
	Points        int       `json:"points"`
	DueAt         *string   `json:"dueAt"`
	CreatedAt     time.Time `json:"createdAt"`
	UpdatedAt     time.Time `json:"updatedAt"`
}

func taskResponseFromModel(item *models.Task) taskResponse {
	// Older Android builds require a number. Zero does not identify a user.
	var creatorID int64
	if item.CreatorID != nil {
		creatorID = *item.CreatorID
	}
	var dueAt *string
	if item.DueAt != nil {
		value := item.DueAt.Format(dateLayout)
		dueAt = &value
	}
	return taskResponse{
		TaskID:        item.ID,
		FamilyGroupID: item.FamilyGroupID,
		CreatorID:     creatorID,
		AssigneeID:    item.AssigneeID,
		Name:          item.TaskName,
		Description:   item.Description,
		Status:        item.Status,
		Points:        item.Points,
		DueAt:         dueAt,
		CreatedAt:     item.CreatedAt,
		UpdatedAt:     item.UpdatedAt,
	}
}

func (h *Handler) authenticatedUserID(w http.ResponseWriter, r *http.Request) (int64, bool) {
	userID, ok := middleware.UserID(r.Context())
	if !ok {
		h.writeError(w, r, http.StatusUnauthorized, "UNAUTHORIZED", "Требуется авторизация")
	}
	return userID, ok
}

func (h *Handler) pathInt64(w http.ResponseWriter, r *http.Request, name string) (int64, bool) {
	value, err := strconv.ParseInt(r.PathValue(name), 10, 64)
	if err != nil || value <= 0 {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректный параметр пути")
		return 0, false
	}
	return value, true
}

func (h *Handler) parseOptionalDate(w http.ResponseWriter, r *http.Request, value *string) (*time.Time, bool) {
	if value == nil {
		return nil, true
	}
	parsed, err := time.Parse(dateLayout, *value)
	if err != nil {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "dueAt должен быть в формате YYYY-MM-DD")
		return nil, false
	}
	return &parsed, true
}

func (h *Handler) writeServiceError(w http.ResponseWriter, r *http.Request, err error, message string) bool {
	if err == nil {
		return false
	}

	switch {
	case errors.Is(err, task.ErrInvalidInput):
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректные данные запроса")
	case errors.Is(err, task.ErrTaskNotFound):
		h.writeError(w, r, http.StatusNotFound, "TASK_NOT_FOUND", "Задача не найдена")
	case errors.Is(err, task.ErrFamilyNotFound):
		h.writeError(w, r, http.StatusNotFound, "FAMILY_NOT_FOUND", "Семья не найдена")
	case errors.Is(err, task.ErrNotFamilyMember), errors.Is(err, task.ErrForbidden):
		h.writeError(w, r, http.StatusForbidden, "FORBIDDEN", "Недостаточно прав")
	case errors.Is(err, task.ErrInvalidTransition):
		h.writeError(w, r, http.StatusConflict, "INVALID_TASK_TRANSITION", "Недопустимый переход состояния задачи")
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

type optionalInt64 struct {
	Set   bool
	Value *int64
}

func (o *optionalInt64) UnmarshalJSON(data []byte) error {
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
