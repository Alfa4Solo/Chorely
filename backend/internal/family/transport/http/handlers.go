package http

import (
	"encoding/json"
	"errors"
	"io"
	"log/slog"
	"net/http"
	"strconv"
	"strings"
	"time"

	"chorly/m/internal/family"
	"chorly/m/internal/family/service"
	"chorly/m/internal/middleware"
	"chorly/m/internal/models"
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

func (h *Handler) CreateFamily(w http.ResponseWriter, r *http.Request) {
	var request struct {
		Name string `json:"name"`
	}
	if err := decodeJSON(w, r, &request); err != nil || strings.TrimSpace(request.Name) == "" {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	familyGroup, member, err := h.service.CreateFamily(r.Context(), userID, request.Name)
	if h.writeServiceError(w, r, err, "create family failed") {
		return
	}

	w.WriteHeader(http.StatusCreated)
	h.writeJSON(w, r, familyResponseFromModel(familyGroup, member))
}

func (h *Handler) GetFamily(w http.ResponseWriter, r *http.Request) {
	familyGroupID, ok := h.pathInt64(w, r, "familyGroupId")
	if !ok {
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	familyGroup, member, err := h.service.GetFamily(r.Context(), userID, familyGroupID)
	if h.writeServiceError(w, r, err, "load family failed") {
		return
	}
	h.writeJSON(w, r, familyResponseFromModel(familyGroup, member))
}

func (h *Handler) GetJoinPreview(w http.ResponseWriter, r *http.Request) {
	if _, ok := h.authenticatedUserID(w, r); !ok {
		return
	}

	preview, err := h.service.GetJoinPreview(r.Context(), r.PathValue("code"))
	if h.writeServiceError(w, r, err, "load family join preview failed") {
		return
	}
	h.writeJSON(w, r, joinPreviewResponseFromModel(preview))
}

func (h *Handler) JoinFamily(w http.ResponseWriter, r *http.Request) {
	var request struct {
		InviteCode string `json:"inviteCode"`
	}
	if err := decodeJSON(w, r, &request); err != nil || strings.TrimSpace(request.InviteCode) == "" {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	member, err := h.service.JoinFamily(r.Context(), userID, request.InviteCode)
	if h.writeServiceError(w, r, err, "join family failed") {
		return
	}
	h.writeJSON(w, r, memberResponseFromModel(member))
}

func (h *Handler) ListMembers(w http.ResponseWriter, r *http.Request) {
	familyGroupID, ok := h.pathInt64(w, r, "familyGroupId")
	if !ok {
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	members, err := h.service.ListMembers(r.Context(), userID, familyGroupID)
	if h.writeServiceError(w, r, err, "list family members failed") {
		return
	}

	response := make([]familyMemberResponse, 0, len(members))
	for i := range members {
		response = append(response, memberResponseFromModel(&members[i]))
	}
	h.writeJSON(w, r, response)
}

func (h *Handler) UpdateMemberRole(w http.ResponseWriter, r *http.Request) {
	familyGroupID, memberID, ok := h.memberPathValues(w, r)
	if !ok {
		return
	}

	var request struct {
		Role string `json:"role"`
	}
	if err := decodeJSON(w, r, &request); err != nil || strings.TrimSpace(request.Role) == "" {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	member, err := h.service.UpdateMemberRole(r.Context(), userID, familyGroupID, memberID, request.Role)
	if h.writeServiceError(w, r, err, "update family member role failed") {
		return
	}
	h.writeJSON(w, r, memberResponseFromModel(member))
}

func (h *Handler) UpdateMemberRoleName(w http.ResponseWriter, r *http.Request) {
	familyGroupID, memberID, ok := h.memberPathValues(w, r)
	if !ok {
		return
	}

	var request struct {
		RoleDisplayName optionalString `json:"roleDisplayName"`
	}
	if err := decodeJSON(w, r, &request); err != nil {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}
	if !request.RoleDisplayName.Set {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Укажите roleDisplayName или null")
		return
	}
	if request.RoleDisplayName.Value != nil && strings.TrimSpace(*request.RoleDisplayName.Value) == "" {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Название роли не может быть пустым; используйте null для удаления")
		return
	}

	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	member, err := h.service.UpdateMemberRoleName(r.Context(), userID, familyGroupID, memberID, request.RoleDisplayName.Value)
	if h.writeServiceError(w, r, err, "update family member role name failed") {
		return
	}
	h.writeJSON(w, r, memberResponseFromModel(member))
}

func (h *Handler) RenameFamily(w http.ResponseWriter, r *http.Request) {
	familyGroupID, ok := h.pathInt64(w, r, "familyGroupId")
	if !ok {
		return
	}

	var request struct {
		Name string `json:"name"`
	}
	if err := decodeJSON(w, r, &request); err != nil || strings.TrimSpace(request.Name) == "" {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	familyGroup, err := h.service.RenameFamily(r.Context(), userID, familyGroupID, request.Name)
	if h.writeServiceError(w, r, err, "rename family failed") {
		return
	}

	_, member, err := h.service.GetFamily(r.Context(), userID, familyGroupID)
	if h.writeServiceError(w, r, err, "load renamed family failed") {
		return
	}
	h.writeJSON(w, r, familyResponseFromModel(familyGroup, member))
}

func (h *Handler) LeaveFamily(w http.ResponseWriter, r *http.Request) {
	familyGroupID, ok := h.pathInt64(w, r, "familyGroupId")
	if !ok {
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}

	query := r.URL.Query()
	var successorID int64
	if query.Has("successorUserId") {
		var err error
		successorID, err = strconv.ParseInt(query.Get("successorUserId"), 10, 64)
		if err != nil || successorID <= 0 {
			h.writeServiceError(w, r, family.ErrInvalidInput, "leave family failed")
			return
		}
	}
	confirmation := query.Get("confirmDeletion")
	if (query.Has("confirmDeletion") && confirmation != "true" && confirmation != "false") ||
		(successorID != 0 && confirmation == "true") {
		h.writeServiceError(w, r, family.ErrInvalidInput, "leave family failed")
		return
	}
	if _, err := h.service.LeaveFamily(r.Context(), userID, familyGroupID, successorID, confirmation == "true"); h.writeServiceError(w, r, err, "leave family failed") {
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

func (h *Handler) DeleteFamily(w http.ResponseWriter, r *http.Request) {
	familyGroupID, ok := h.pathInt64(w, r, "familyGroupId")
	if !ok {
		return
	}
	userID, ok := h.authenticatedUserID(w, r)
	if !ok {
		return
	}
	if r.URL.Query().Get("confirmDeletion") != "true" {
		h.writeServiceError(w, r, family.ErrConfirmFamilyDeletion, "delete family failed")
		return
	}
	if h.writeServiceError(w, r, h.service.DeleteFamily(r.Context(), userID, familyGroupID), "delete family failed") {
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

type familyResponse struct {
	FamilyGroupID int64     `json:"familyGroupId"`
	Name          string    `json:"name"`
	OwnerID       int64     `json:"ownerId"`
	InviteCode    *string   `json:"inviteCode,omitempty"`
	CreatedAt     time.Time `json:"createdAt"`
}

type joinPreviewResponse struct {
	FamilyGroupID int64  `json:"familyGroupId"`
	Name          string `json:"name"`
	MemberCount   int    `json:"memberCount"`
}

type familyMemberResponse struct {
	UserID          int64     `json:"userId"`
	Email           string    `json:"email"`
	Name            string    `json:"name"`
	Role            string    `json:"role"`
	RoleDisplayName *string   `json:"roleDisplayName"`
	IsOwner         bool      `json:"isOwner"`
	FamilyJoinedAt  time.Time `json:"familyJoinedAt"`
}

func familyResponseFromModel(familyGroup *models.Family, requester *models.FamilyMember) familyResponse {
	response := familyResponse{
		FamilyGroupID: familyGroup.ID,
		Name:          familyGroup.Name,
		OwnerID:       familyGroup.OwnerUserID,
		CreatedAt:     familyGroup.CreatedAt,
	}
	if requester.Role == "parent" {
		response.InviteCode = &familyGroup.InviteCode
	}
	return response
}

func joinPreviewResponseFromModel(preview *models.FamilyJoinPreview) joinPreviewResponse {
	return joinPreviewResponse{
		FamilyGroupID: preview.FamilyGroupID,
		Name:          preview.Name,
		MemberCount:   preview.MemberCount,
	}
}

func memberResponseFromModel(member *models.FamilyMember) familyMemberResponse {
	return familyMemberResponse{
		UserID:          member.UserID,
		Email:           member.Email,
		Name:            member.Name,
		Role:            member.Role,
		RoleDisplayName: member.RoleDisplayName,
		IsOwner:         member.IsOwner,
		FamilyJoinedAt:  member.FamilyJoinedAt,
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

func (h *Handler) memberPathValues(w http.ResponseWriter, r *http.Request) (int64, int64, bool) {
	familyGroupID, ok := h.pathInt64(w, r, "familyGroupId")
	if !ok {
		return 0, 0, false
	}
	memberID, ok := h.pathInt64(w, r, "userId")
	if !ok {
		return 0, 0, false
	}
	return familyGroupID, memberID, true
}

func (h *Handler) writeServiceError(w http.ResponseWriter, r *http.Request, err error, message string) bool {
	if err == nil {
		return false
	}

	switch {
	case errors.Is(err, family.ErrInvalidInput):
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректные данные запроса")
	case errors.Is(err, family.ErrInviteNotFound):
		h.writeError(w, r, http.StatusNotFound, "INVITE_NOT_FOUND", "Код приглашения не найден")
	case errors.Is(err, family.ErrFamilyNotFound):
		h.writeError(w, r, http.StatusNotFound, "FAMILY_NOT_FOUND", "Семья не найдена")
	case errors.Is(err, family.ErrMemberNotFound):
		h.writeError(w, r, http.StatusNotFound, "MEMBER_NOT_FOUND", "Участник семьи не найден")
	case errors.Is(err, family.ErrNotFamilyMember), errors.Is(err, family.ErrForbidden):
		h.writeError(w, r, http.StatusForbidden, "FORBIDDEN", "Недостаточно прав")
	case errors.Is(err, family.ErrAlreadyInFamily):
		h.writeError(w, r, http.StatusConflict, "ALREADY_IN_FAMILY", "Вы уже состоите в семье")
	case errors.Is(err, family.ErrSuccessorRequired):
		h.writeError(w, r, http.StatusConflict, "SUCCESSOR_REQUIRED", "Выберите другого родителя для передачи прав владельца")
	case errors.Is(err, family.ErrInvalidSuccessor):
		h.writeError(w, r, http.StatusConflict, "INVALID_SUCCESSOR", "Выбранный участник больше не может стать владельцем")
	case errors.Is(err, family.ErrConfirmFamilyDeletion):
		h.writeError(w, r, http.StatusConflict, "CONFIRM_FAMILY_DELETION", "Подтвердите удаление семьи")
	case errors.Is(err, family.ErrOwnerMustBeParent):
		h.writeError(w, r, http.StatusConflict, "OWNER_MUST_BE_PARENT", "Чтобы сменить роль владельца на «Ребёнок», сначала передайте права другому родителю")
	case errors.Is(err, family.ErrFamilyMustHaveParent):
		h.writeError(w, r, http.StatusConflict, "FAMILY_MUST_HAVE_PARENT", "В семье должен остаться хотя бы один родитель")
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
