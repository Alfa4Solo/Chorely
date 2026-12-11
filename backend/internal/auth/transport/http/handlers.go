package http

import (
	"chorly/m/internal/auth"
	"chorly/m/internal/auth/service"
	"chorly/m/internal/auth/token"
	"chorly/m/internal/family"
	"chorly/m/internal/middleware"
	"chorly/m/internal/models"
	"encoding/json"
	"errors"
	"io"
	"log/slog"
	"net/http"
	"net/mail"
	"net/url"
	"strconv"
	"strings"
	"time"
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

func (h *Handler) MagicLink(w http.ResponseWriter, r *http.Request) {
	var request struct {
		Email string `json:"email"`
	}
	if err := decodeJSON(w, r, &request); err != nil {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	email := strings.TrimSpace(request.Email)
	address, err := mail.ParseAddress(email)
	if err != nil || len(email) > 254 || address.Address != email {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Укажите корректный email")
		return
	}

	if err := h.service.RequestMagicLink(r.Context(), strings.ToLower(email)); err != nil {
		if errors.Is(err, service.ErrEmailDelivery) {
			h.logger.ErrorContext(r.Context(), "magic link delivery failed",
				"request_id", middleware.RequestID(r.Context()),
				"error", err,
			)
			w.WriteHeader(http.StatusAccepted)
			return
		}

		h.logger.ErrorContext(r.Context(), "magic link request failed",
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
		h.writeError(w, r, http.StatusInternalServerError, "INTERNAL_ERROR", "Не удалось запросить ссылку для входа")
		return
	}

	w.WriteHeader(http.StatusAccepted)
}

func (h *Handler) Verify(w http.ResponseWriter, r *http.Request) {
	var request struct {
		Token string `json:"token"`
	}
	if err := decodeJSON(w, r, &request); err != nil || request.Token == "" {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	tokens, err := h.service.VerifyMagicLink(r.Context(), request.Token)
	if errors.Is(err, auth.ErrInvalidMagicLink) {
		h.writeError(w, r, http.StatusUnauthorized, "INVALID_MAGIC_LINK", "Ссылка недействительна или срок её действия истёк")
		return
	}
	if err != nil {
		h.logger.ErrorContext(r.Context(), "magic link verification failed",
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
		h.writeError(w, r, http.StatusInternalServerError, "INTERNAL_ERROR", "Не удалось выполнить вход")
		return
	}

	h.writeAuthTokens(w, r, tokens)
}

func (h *Handler) Refresh(w http.ResponseWriter, r *http.Request) {
	var request struct {
		RefreshToken string `json:"refreshToken"`
	}
	if err := decodeJSON(w, r, &request); err != nil || request.RefreshToken == "" {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	tokens, err := h.service.RefreshSession(r.Context(), request.RefreshToken)
	if errors.Is(err, auth.ErrRefreshTokenReuse) {
		h.logger.WarnContext(r.Context(), "refresh token reuse detected; session revoked",
			"request_id", middleware.RequestID(r.Context()),
		)
	}
	if errors.Is(err, auth.ErrInvalidRefreshToken) || errors.Is(err, auth.ErrRefreshTokenReuse) {
		h.writeError(w, r, http.StatusUnauthorized, "INVALID_REFRESH_TOKEN", "Сессия недействительна. Войдите снова")
		return
	}
	if err != nil {
		h.logger.ErrorContext(r.Context(), "refresh session failed",
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
		h.writeError(w, r, http.StatusInternalServerError, "INTERNAL_ERROR", "Не удалось обновить сессию")
		return
	}

	h.writeAuthTokens(w, r, tokens)
}

func (h *Handler) Logout(w http.ResponseWriter, r *http.Request) {
	var request struct {
		RefreshToken string `json:"refreshToken"`
	}
	if err := decodeJSON(w, r, &request); err != nil || request.RefreshToken == "" {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}

	if err := h.service.Logout(r.Context(), request.RefreshToken); err != nil {
		h.logger.ErrorContext(r.Context(), "logout failed",
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
		h.writeError(w, r, http.StatusInternalServerError, "INTERNAL_ERROR", "Не удалось завершить сессию")
		return
	}
	w.WriteHeader(http.StatusNoContent)
}

type optionalString struct {
	Set   bool
	Value *string
}

func (o *optionalString) UnmarshalJSON(data []byte) error {
	o.Set = true
	return json.Unmarshal(data, &o.Value)
}

func (h *Handler) PatchProfile(w http.ResponseWriter, r *http.Request) {
	var request struct {
		Name            optionalString `json:"name"`
		RoleDisplayName optionalString `json:"roleDisplayName"`
	}
	if err := decodeJSON(w, r, &request); err != nil {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректное тело запроса")
		return
	}
	if !request.Name.Set && !request.RoleDisplayName.Set {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Укажите хотя бы одно поле для обновления")
		return
	}

	var name *string
	if request.Name.Set {
		if request.Name.Value == nil {
			h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Имя не может быть null")
			return
		}
		value := strings.TrimSpace(*request.Name.Value)
		if value == "" {
			h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Имя не может быть пустым")
			return
		}
		name = &value
	}

	var roleDisplayName *string
	if request.RoleDisplayName.Set && request.RoleDisplayName.Value != nil {
		value := strings.TrimSpace(*request.RoleDisplayName.Value)
		if value == "" {
			h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Название роли не может быть пустым; используйте null для удаления")
			return
		}
		roleDisplayName = &value
	}

	userID, ok := middleware.UserID(r.Context())
	if !ok {
		h.writeError(w, r, http.StatusUnauthorized, "UNAUTHORIZED", "Требуется авторизация")
		return
	}
	user, err := h.service.UpdateProfile(r.Context(), userID, name, roleDisplayName, request.RoleDisplayName.Set)
	if errors.Is(err, auth.ErrUserNotFound) {
		h.writeError(w, r, http.StatusUnauthorized, "UNAUTHORIZED", "Пользователь не найден")
		return
	}
	if err != nil {
		h.logger.ErrorContext(r.Context(), "update user profile failed",
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
		h.writeError(w, r, http.StatusInternalServerError, "INTERNAL_ERROR", "Не удалось обновить профиль")
		return
	}
	h.writeJSON(w, r, userResponseFromModel(user))
}

func (h *Handler) Me(w http.ResponseWriter, r *http.Request) {
	userID, ok := middleware.UserID(r.Context())
	if !ok {
		h.writeError(w, r, http.StatusUnauthorized, "UNAUTHORIZED", "Требуется авторизация")
		return
	}

	user, err := h.service.Me(r.Context(), userID)
	if errors.Is(err, auth.ErrUserNotFound) {
		h.writeError(w, r, http.StatusUnauthorized, "UNAUTHORIZED", "Пользователь не найден")
		return
	}
	if err != nil {
		h.logger.ErrorContext(r.Context(), "load user profile failed",
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
		h.writeError(w, r, http.StatusInternalServerError, "INTERNAL_ERROR", "Не удалось загрузить профиль")
		return
	}

	h.writeJSON(w, r, userResponseFromModel(user))
}

func (h *Handler) DeleteMe(w http.ResponseWriter, r *http.Request) {
	userID, ok := middleware.UserID(r.Context())
	if !ok {
		h.writeError(w, r, http.StatusUnauthorized, "UNAUTHORIZED", "Требуется авторизация")
		return
	}

	query, err := url.ParseQuery(r.URL.RawQuery)
	if err != nil {
		h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Некорректные данные запроса")
		return
	}
	var successorUserID int64
	if values, supplied := query["successorUserId"]; supplied {
		successorUserID, err = strconv.ParseInt(values[0], 10, 64)
		if len(values) != 1 || err != nil || successorUserID <= 0 {
			h.writeError(w, r, http.StatusBadRequest, "BAD_REQUEST", "Укажите корректный идентификатор нового владельца")
			return
		}
	}

	err = h.service.DeleteAccount(r.Context(), userID, successorUserID)
	if errors.Is(err, auth.ErrUserNotFound) {
		h.writeError(w, r, http.StatusUnauthorized, "UNAUTHORIZED", "Пользователь не найден")
		return
	}
	if errors.Is(err, auth.ErrUserIsFamilyOwner) {
		h.writeError(w, r, http.StatusConflict, "FAMILY_OWNER", "Выберите другого родителя для передачи прав владельца или удалите семью отдельным действием")
		return
	}
	if errors.Is(err, auth.ErrInvalidAccountSuccessor) {
		h.writeError(w, r, http.StatusConflict, "INVALID_SUCCESSOR", "Выбранный участник больше не может стать владельцем")
		return
	}
	if errors.Is(err, family.ErrFamilyMustHaveParent) {
		h.writeError(w, r, http.StatusConflict, "FAMILY_MUST_HAVE_PARENT", "Перед удалением аккаунта назначьте владельцу семьи роль родителя")
		return
	}
	if errors.Is(err, auth.ErrAccountFamilyChanged) {
		h.writeError(w, r, http.StatusConflict, "FAMILY_CHANGED", "Состав семьи изменился. Обновите данные и подтвердите удаление заново")
		return
	}
	if err != nil {
		h.logger.ErrorContext(r.Context(), "delete account failed",
			"request_id", middleware.RequestID(r.Context()),
			"error", err,
		)
		h.writeError(w, r, http.StatusInternalServerError, "INTERNAL_ERROR", "Не удалось удалить аккаунт")
		return
	}

	w.WriteHeader(http.StatusNoContent)
}

type userResponse struct {
	UserID          int64     `json:"userId"`
	Email           string    `json:"email"`
	Name            string    `json:"name"`
	Role            string    `json:"role"`
	RoleDisplayName *string   `json:"roleDisplayName"`
	FamilyGroupID   *int64    `json:"familyGroupId"`
	CreatedAt       time.Time `json:"createdAt"`
}

func userResponseFromModel(user *models.User) userResponse {
	return userResponse{
		UserID:          user.ID,
		Email:           user.Email,
		Name:            user.Name,
		Role:            user.Role,
		RoleDisplayName: user.RoleDisplayName,
		FamilyGroupID:   user.FamilyGroupID,
		CreatedAt:       user.CreatedAt,
	}
}

type authTokensResponse struct {
	AccessToken  string       `json:"accessToken"`
	RefreshToken string       `json:"refreshToken"`
	TokenType    string       `json:"tokenType"`
	ExpiresIn    int64        `json:"expiresIn"`
	User         userResponse `json:"user"`
}

func (h *Handler) writeAuthTokens(w http.ResponseWriter, r *http.Request, tokens *service.Tokens) {
	w.Header().Set("Cache-Control", "no-store")
	h.writeJSON(w, r, authTokensResponse{
		AccessToken:  tokens.AccessToken,
		RefreshToken: tokens.RefreshToken,
		TokenType:    "Bearer",
		ExpiresIn:    int64(token.AccessTokenTTL / time.Second),
		User:         userResponseFromModel(tokens.User),
	})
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
